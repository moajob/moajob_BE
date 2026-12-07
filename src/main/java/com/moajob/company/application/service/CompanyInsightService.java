package com.moajob.company.application.service;

import com.moajob.ai.application.port.out.AiCompanyOverview;
import com.moajob.ai.application.port.out.AiCompanyPlan;
import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.company.application.port.in.CompanyPlanUseCase;
import com.moajob.company.application.port.in.CompanyReadinessUseCase;
import com.moajob.company.application.port.in.GetReadinessSummariesUseCase;
import com.moajob.company.application.port.in.GetWishCompaniesUseCase;
import com.moajob.company.application.port.out.CompanyPlanRepositoryPort;
import com.moajob.company.domain.CompanyOverview;
import com.moajob.company.domain.CompanyPlan;
import com.moajob.company.domain.WishCompanies;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.portfolio.application.port.in.FindMyPortfolioTextUseCase;
import com.moajob.resume.application.port.in.FindMyResumeTextUseCase;
import com.moajob.user.application.port.in.GetAiProfileUseCase;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyInsightService implements CompanyReadinessUseCase, CompanyPlanUseCase, GetReadinessSummariesUseCase {

    private final GetAiProfileUseCase getAiProfileUseCase;
    private final GetWishCompaniesUseCase getWishCompaniesUseCase;
    private final FindMyResumeTextUseCase findMyResumeTextUseCase;
    private final FindMyPortfolioTextUseCase findMyPortfolioTextUseCase;
    private final AiServerPort aiServerPort;
    private final CompanyPlanRepositoryPort planRepository;
    private final Clock clock;

    public CompanyInsightService(GetAiProfileUseCase getAiProfileUseCase,
                                 GetWishCompaniesUseCase getWishCompaniesUseCase,
                                 FindMyResumeTextUseCase findMyResumeTextUseCase,
                                 FindMyPortfolioTextUseCase findMyPortfolioTextUseCase, AiServerPort aiServerPort,
                                 CompanyPlanRepositoryPort planRepository, Clock clock) {
        this.getAiProfileUseCase = getAiProfileUseCase;
        this.getWishCompaniesUseCase = getWishCompaniesUseCase;
        this.findMyResumeTextUseCase = findMyResumeTextUseCase;
        this.findMyPortfolioTextUseCase = findMyPortfolioTextUseCase;
        this.aiServerPort = aiServerPort;
        this.planRepository = planRepository;
        this.clock = clock;
    }

    @Override
    public List<CompanyOverview> getReadiness(Long userId) {
        List<String> companies = getWishCompaniesUseCase.getWishCompanies(userId);
        if (companies.isEmpty()) {
            return List.of(); // AI는 회사 1개 이상을 요구한다
        }
        AiProfile profile = getAiProfileUseCase.getAiProfile(userId);
        return aiServerPort.companyReadiness(companies, profile).companies().stream()
                .map(CompanyInsightService::toOverview)
                .toList();
    }

    @Override
    public List<ReadinessSummary> getReadinessSummaries(Long userId) {
        return getReadiness(userId).stream()
                .map(o -> new ReadinessSummary(o.company(), o.newPostings(), o.readiness()))
                .toList();
    }

    // AI(Claude) 호출이 20~40초 걸리므로 트랜잭션을 걸지 않는다. 저장만 짧게 한다.
    @Override
    public CompanyPlan createPlan(Long userId, String company) {
        String name = WishCompanies.normalizeName(company);
        if (name.isEmpty() || name.length() > WishCompanies.MAX_NAME_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST,
                    "회사 이름은 1~" + WishCompanies.MAX_NAME_LENGTH + "자로 입력해 주세요.");
        }
        AiProfile profile = getAiProfileUseCase.getAiProfile(userId);
        String resumeText = findMyResumeTextUseCase.findMyResumeText(userId).orElse(null);
        String portfolioText = findMyPortfolioTextUseCase.findMyPortfolioText(userId).orElse(null);

        AiCompanyPlan result = aiServerPort.companyPlan(name, profile, resumeText, portfolioText);

        AiCompanyPlan.Plan p = result.plan();
        CompanyPlan.Plan plan = new CompanyPlan.Plan(
                p.summary(),
                p.gaps() == null ? null : p.gaps().stream()
                        .map(g -> new CompanyPlan.Gap(g.skill(), g.why(), g.priority())).toList(),
                p.learningPlan() == null ? null : p.learningPlan().stream()
                        .map(s -> new CompanyPlan.Step(s.title(), s.detail(), s.weeks())).toList(),
                p.projectIdeas(), p.resumeTips(), p.portfolioTips());
        return planRepository.save(new CompanyPlan(null, userId, name, result.readiness(),
                result.topSkills().stream().map(CompanyInsightService::toTopSkill).toList(),
                result.missingSkills(), plan, clock.instant()));
    }

    @Override
    @Transactional(readOnly = true)
    public PlanPage list(Long userId, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page >= 0, size 1.." + MAX_PAGE_SIZE);
        }
        return new PlanPage(planRepository.findByUserId(userId, page, size), page, size,
                planRepository.countByUserId(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public CompanyPlan get(Long userId, Long planId) {
        // 남의 계획이면 403이 아니라 404로 답해, 그 id가 있다는 사실도 알려 주지 않는다.
        return planRepository.findById(planId)
                .filter(p -> p.isOwnedBy(userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "준비 계획을 찾을 수 없습니다."));
    }

    private static CompanyOverview toOverview(AiCompanyOverview c) {
        return new CompanyOverview(c.company(), c.postingCount(), c.openPostings(), c.newPostings(), c.readiness(),
                c.topSkills().stream().map(CompanyInsightService::toTopSkill).toList(),
                c.missingSkills(),
                c.sampleJobs().stream().map(j -> new CompanyOverview.SampleJob(j.id(), j.title(), j.url())).toList());
    }

    private static CompanyOverview.TopSkill toTopSkill(AiCompanyOverview.TopSkill s) {
        return new CompanyOverview.TopSkill(s.name(), s.count(), s.ratio(), s.have());
    }
}
