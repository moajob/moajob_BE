package com.moajob.interest.application.service;

import com.moajob.ai.application.port.out.AiServerPort;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.interest.application.port.in.FindSavedJobIdsUseCase;
import com.moajob.interest.application.port.in.FindUpcomingInterestsUseCase;
import com.moajob.interest.application.port.in.InterestUseCase;
import com.moajob.interest.application.port.out.InterestRepositoryPort;
import com.moajob.interest.domain.InterestStatus;
import com.moajob.interest.domain.InterestedJob;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterestService implements InterestUseCase, FindSavedJobIdsUseCase, FindUpcomingInterestsUseCase {

    private final AiServerPort aiServerPort;
    private final InterestRepositoryPort repository;
    private final Clock clock;

    public InterestService(AiServerPort aiServerPort, InterestRepositoryPort repository, Clock clock) {
        this.aiServerPort = aiServerPort;
        this.repository = repository;
        this.clock = clock;
    }

    // 공고 정보를 AI에서 읽는 동안 DB 연결을 붙잡지 않도록 트랜잭션을 걸지 않는다.
    @Override
    public SaveResult save(Long userId, String jobId) {
        var existing = repository.find(userId, jobId);
        if (existing.isPresent()) {
            return new SaveResult(existing.get(), false);
        }
        Map<String, Object> job = aiServerPort.getJob(jobId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "공고를 찾을 수 없습니다."));
        InterestedJob interest = InterestedJob.save(userId, jobId, text(job, "title"), text(job, "company"),
                text(job, "location"), text(job, "career"), parseDeadline(job.get("deadline")),
                text(job, "source"), text(job, "sourceUrl"), clock.instant());
        return repository.insert(interest)
                .map(saved -> new SaveResult(saved, true))
                // 버튼을 빠르게 두 번 눌러 다른 요청이 먼저 넣었으면 그 건을 돌려준다.
                .orElseGet(() -> new SaveResult(repository.find(userId, jobId).orElseThrow(), false));
    }

    @Override
    @Transactional
    public void remove(Long userId, String jobId) {
        repository.delete(userId, jobId);
    }

    @Override
    @Transactional
    public InterestedJob changeStatus(Long userId, String jobId, InterestStatus status) {
        InterestedJob interest = repository.find(userId, jobId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "저장한 공고가 아닙니다."));
        interest.changeStatus(status, clock.instant());
        return repository.update(interest);
    }

    @Override
    @Transactional(readOnly = true)
    public InterestPage list(Long userId, InterestStatus status, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("page >= 0, size 1.." + MAX_PAGE_SIZE);
        }
        return new InterestPage(repository.findByUser(userId, status, page, size), page, size,
                repository.countByUser(userId, status));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> findSavedJobIds(Long userId, Collection<String> jobIds) {
        if (jobIds.isEmpty()) {
            return Set.of();
        }
        return repository.findSavedJobIds(userId, jobIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UpcomingInterest> findUpcoming(Long userId, LocalDate from, LocalDate to) {
        return repository.findUpcoming(userId, from, to).stream()
                .map(j -> new UpcomingInterest(j.jobId(), j.title(), j.company(), j.deadline(), j.sourceUrl()))
                .toList();
    }

    /** AI GET /jobs/{id}의 deadline은 "YYYY-MM-DD" 또는 null(상시 채용). 모양이 다르면 상시로 본다. */
    static LocalDate parseDeadline(Object value) {
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.toString().strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String text(Map<String, Object> job, String key) {
        Object value = job.get(key);
        return value == null ? null : value.toString();
    }
}
