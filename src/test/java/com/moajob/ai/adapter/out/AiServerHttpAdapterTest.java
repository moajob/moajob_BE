package com.moajob.ai.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.ai.application.port.out.AiRecommendation;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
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
                  "url": "https://jumpit.example/55644284", "source": "점핏", "expiresAt": 1797242956,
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
