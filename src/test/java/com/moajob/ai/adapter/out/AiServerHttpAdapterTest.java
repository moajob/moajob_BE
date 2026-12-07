package com.moajob.ai.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.moajob.ai.application.port.out.AiCompanyPlan;
import com.moajob.ai.application.port.out.AiCompanyReadiness;
import com.moajob.ai.application.port.out.AiExtractedText;
import com.moajob.ai.application.port.out.AiPortfolioReview;
import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiRecommendation;
import com.moajob.ai.application.port.out.AiTailoredResume;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AiServerHttpAdapterTest {

    private MockRestServiceServer server;
    private AiServerHttpAdapter adapter;
    private final AiProfile profile = new AiProfile("환희", List.of("Java", "Spring Boot"), 0,
            List.of("백엔드"), List.of("서울"), List.of());

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ai.test");
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new AiServerHttpAdapter(builder.build());
    }

    @Test
    void recommend_sends_profile_with_snake_case_keys() {
        server.expect(requestTo("http://ai.test/ai/recommend"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.profile.desired_roles[0]").value("백엔드"))
                .andExpect(jsonPath("$.limit").value(5))
                .andRespond(withSuccess("{\"count\":0,\"jobs\":[]}", MediaType.APPLICATION_JSON));

        AiRecommendation res = adapter.recommend(profile, 5);

        assertThat(res.count()).isZero();
        assertThat(res.jobs()).isEmpty();
        server.verify();
    }

    @Test
    void recommend_parses_job_fields_and_ignores_unknown_ones() {
        // moajob_AI docs/API.md의 응답 예시 모양. description 같은 쓰지 않는 필드와 null 목록이 섞여 와도 읽혀야 한다.
        String json = """
                {"count": 1, "jobs": [{
                  "id": "jumpit#55644284", "title": "백엔드 개발자", "company": "당근",
                  "location": "서울", "experience": "신입", "skills": ["Java"], "description": "본문",
                  "url": "https://jumpit.example/55644284", "source": "점핏", "expiresAt": 1797242956, "postedAt": 1796600000,
                  "score": 90, "matchedSkills": ["Java"], "missingSkills": null, "wishCompany": true,
                  "someNewField": {"nested": 1}
                }]}
                """;
        server.expect(requestTo("http://ai.test/ai/recommend"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiRecommendation.Job job = adapter.recommend(profile, 1).jobs().get(0);

        assertThat(job.id()).isEqualTo("jumpit#55644284");
        assertThat(job.experience()).isEqualTo("신입");
        assertThat(job.expiresAt()).isEqualTo(1797242956L);
        assertThat(job.score()).isEqualTo(90);
        assertThat(job.matchedSkills()).containsExactly("Java");
        assertThat(job.missingSkills()).isEmpty();
        assertThat(job.wishCompany()).isTrue();
        assertThat(job.postedAt()).isEqualTo(1796600000L);
    }

    @Test
    void get_job_encodes_hash_in_id_and_missing_job_is_empty() {
        server.expect(requestTo("http://ai.test/jobs/jumpit%2355644284"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":\"jumpit#55644284\",\"title\":\"백엔드\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://ai.test/jobs/nope"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).body("{\"error\":\"없는 공고\"}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThat(adapter.getJob("jumpit#55644284")).hasValueSatisfying(job ->
                assertThat(job).containsEntry("title", "백엔드"));
        assertThat(adapter.getJob("nope")).isEmpty();
        server.verify();
    }

    @Test
    void get_job_server_error_is_still_ai_server_error() {
        server.expect(requestTo("http://ai.test/jobs/x")).andRespond(withServerError());

        assertThatThrownBy(() -> adapter.getJob("x"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.AI_SERVER_ERROR));
    }

    @Test
    void tailor_resume_sends_job_profile_text_and_parses_result() {
        String json = """
                {"tailoredResume": "# 환희\\n...", "changes": [{"section": "프로젝트", "before": "원문",
                 "after": "수정문", "reason": "이유"}], "emphasizedSkills": ["Java"],
                 "missingRequirements": ["Kubernetes"], "unverifiedSkills": ["Kafka"]}
                """;
        server.expect(requestTo("http://ai.test/ai/resume"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.job.id").value("jumpit#1"))
                .andExpect(jsonPath("$.profile.desired_roles[0]").value("백엔드"))
                .andExpect(jsonPath("$.resumeText").value("이력서 본문"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiTailoredResume res = adapter.tailorResume(Map.of("id", "jumpit#1"), profile, "이력서 본문");

        assertThat(res.changes()).hasSize(1);
        assertThat(res.changes().get(0).after()).isEqualTo("수정문");
        assertThat(res.unverifiedSkills()).containsExactly("Kafka");
    }

    @Test
    void extract_text_parses_result() {
        server.expect(requestTo("http://ai.test/ai/extract-text"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"filename\":\"a.pdf\",\"type\":\"pdf\",\"text\":\"뽑은 글\","
                        + "\"chars\":4,\"truncated\":true}", MediaType.APPLICATION_JSON));

        AiExtractedText res = adapter.extractText("a.pdf", new byte[]{1});

        assertThat(res.text()).isEqualTo("뽑은 글");
        assertThat(res.truncated()).isTrue();
    }

    @Test
    void extract_text_bad_file_is_400_with_ai_message_not_502() {
        server.expect(requestTo("http://ai.test/ai/extract-text"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"스캔한 PDF는 글자를 읽을 수 없습니다.\"}"));

        assertThatThrownBy(() -> adapter.extractText("scan.pdf", new byte[]{1}))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
                    assertThat(e.getMessage()).isEqualTo("스캔한 PDF는 글자를 읽을 수 없습니다.");
                });
    }

    @Test
    void company_readiness_sends_names_and_parses_cards() {
        String json = """
                {"companies": [{"company": "당근", "postingCount": 12, "openPostings": 9, "newPostings": 2,
                  "readiness": 64, "topSkills": [{"name": "AWS", "count": 8, "ratio": 0.67, "have": true}],
                  "missingSkills": ["Kotlin"], "sampleJobs": [{"id": "gh#daangn#1", "title": "백엔드", "url": "https://x"}]}]}
                """;
        server.expect(requestTo("http://ai.test/ai/companies"))
                .andExpect(jsonPath("$.companies[0]").value("당근"))
                .andExpect(jsonPath("$.profile.desired_roles[0]").value("백엔드"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiCompanyReadiness res = adapter.companyReadiness(List.of("당근"), profile);

        assertThat(res.companies().get(0).readiness()).isEqualTo(64);
        assertThat(res.companies().get(0).topSkills().get(0).ratio()).isEqualTo(0.67);
        assertThat(res.companies().get(0).sampleJobs().get(0).id()).isEqualTo("gh#daangn#1");
    }

    @Test
    void company_plan_parses_plan_and_sends_empty_strings_for_missing_texts() {
        String json = """
                {"company": "당근", "readiness": 64, "topSkills": [], "missingSkills": ["Kotlin"], "postingCount": 12,
                 "plan": {"summary": "요약", "gaps": [{"skill": "Kotlin", "why": "이유", "priority": "high"}],
                  "learningPlan": [{"title": "Kotlin 기초", "detail": "내용", "weeks": 2}],
                  "projectIdeas": ["아이디어"], "resumeTips": [], "portfolioTips": []}}
                """;
        server.expect(requestTo("http://ai.test/ai/company"))
                .andExpect(jsonPath("$.company").value("당근"))
                .andExpect(jsonPath("$.resumeText").value(""))
                .andExpect(jsonPath("$.portfolioText").value(""))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiCompanyPlan res = adapter.companyPlan("당근", profile, null, null);

        assertThat(res.plan().gaps().get(0).priority()).isEqualTo("high");
        assertThat(res.plan().learningPlan().get(0).weeks()).isEqualTo(2);
    }

    @Test
    void company_without_postings_is_400_with_ai_message_but_llm_failure_is_502() {
        server.expect(requestTo("http://ai.test/ai/company"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"'없는회사' 회사의 공고가 아직 없습니다.\"}"));
        server.expect(requestTo("http://ai.test/ai/company"))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"LLM 실패\"}"));

        assertThatThrownBy(() -> adapter.companyPlan("없는회사", profile, null, null))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
                    assertThat(e.getMessage()).isEqualTo("'없는회사' 회사의 공고가 아직 없습니다.");
                });
        assertThatThrownBy(() -> adapter.companyPlan("당근", profile, null, null))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.AI_SERVER_ERROR));
    }

    @Test
    void portfolio_review_maps_snake_case_scores_and_omits_job_when_absent() {
        String json = """
                {"scores": {"project_description": {"score": 4, "evidence": "a"}, "tech_rationale": {"score": 3, "evidence": "b"},
                  "problem_solving": {"score": 2, "evidence": "c"}, "documentation": {"score": 4, "evidence": "d"}},
                 "strengths": ["강점"], "improvements": ["개선"], "suggestions": [{"target": "README", "suggestion": "추가"}],
                 "source": "me/app"}
                """;
        server.expect(requestTo("http://ai.test/ai/portfolio"))
                .andExpect(jsonPath("$.portfolioUrl").value("https://github.com/me/app"))
                .andExpect(jsonPath("$.portfolioText").value(""))
                .andExpect(jsonPath("$.job").doesNotExist())
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiPortfolioReview res = adapter.reviewPortfolio(null, "https://github.com/me/app", null);

        assertThat(res.scores().problemSolving().score()).isEqualTo(2);
        assertThat(res.scores().techRationale().evidence()).isEqualTo("b");
        assertThat(res.source()).isEqualTo("me/app");
    }

    @Test
    void portfolio_unreadable_repo_is_400_with_ai_message() {
        server.expect(requestTo("http://ai.test/ai/portfolio"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"me/x 저장소나 README를 찾지 못했습니다.\"}"));

        assertThatThrownBy(() -> adapter.reviewPortfolio(null, "https://github.com/me/x", null))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST);
                    assertThat(e.getMessage()).isEqualTo("me/x 저장소나 README를 찾지 못했습니다.");
                });
    }

    @Test
    void ai_server_error_becomes_business_exception() {
        server.expect(requestTo("http://ai.test/ai/resume"))
                .andRespond(withServerError().body("{\"error\":\"llm failed\"}").contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> adapter.tailorResume(Map.of("id", "x"), profile, "이력서"))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.AI_SERVER_ERROR));
    }
}
