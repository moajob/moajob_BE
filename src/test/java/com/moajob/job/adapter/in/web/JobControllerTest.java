package com.moajob.job.adapter.in.web;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.job.application.port.in.GetRecommendationsUseCase;
import com.moajob.job.application.port.in.GetRecommendationsUseCase.Recommendations;
import com.moajob.job.domain.RecommendedJob;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(JobController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class JobControllerTest {

    private static final Instant BASE = Instant.parse("2026-12-07T00:00:00Z");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GetRecommendationsUseCase useCase;

    @Test
    void recommendations_use_token_user_and_match_frontend_dto_names() throws Exception {
        RecommendedJob job = new RecommendedJob("jumpit#1", "백엔드 개발자", "당근", "서울", "신입",
                Instant.parse("2026-12-20T14:59:59Z"), "점핏", "https://jumpit.example/1", 85,
                List.of("Java"), List.of("Kotlin"), true);
        given(useCase.getRecommendations(7L, 20)).willReturn(new Recommendations(BASE, List.of(job), Set.of("jumpit#1")));

        mockMvc.perform(get("/api/jobs/recommendations").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseDate").value("2026-12-07T00:00:00Z"))
                .andExpect(jsonPath("$.jobs[0].id").value("jumpit#1"))
                .andExpect(jsonPath("$.jobs[0].fitScore").value(85))
                .andExpect(jsonPath("$.jobs[0].career").value("신입"))
                .andExpect(jsonPath("$.jobs[0].deadline").value("2026-12-20T14:59:59Z"))
                .andExpect(jsonPath("$.jobs[0].sourceUrl").value("https://jumpit.example/1"))
                .andExpect(jsonPath("$.jobs[0].matchedSkills[0]").value("Java"))
                .andExpect(jsonPath("$.jobs[0].wishCompany").value(true))
                .andExpect(jsonPath("$.jobs[0].saved").value(true));
    }

    @Test
    void always_open_job_has_null_deadline() throws Exception {
        RecommendedJob job = new RecommendedJob("gh#x#1", "t", "c", null, null, null, "s", null, 50,
                List.of(), List.of(), false);
        given(useCase.getRecommendations(7L, 5)).willReturn(new Recommendations(BASE, List.of(job), Set.of()));

        mockMvc.perform(get("/api/jobs/recommendations?limit=5").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobs[0].deadline").isEmpty())
                .andExpect(jsonPath("$.jobs[0].saved").value(false));
    }

    @Test
    void without_token_is_401() throws Exception {
        mockMvc.perform(get("/api/jobs/recommendations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void limit_out_of_range_is_400() throws Exception {
        mockMvc.perform(get("/api/jobs/recommendations?limit=0").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mockMvc.perform(get("/api/jobs/recommendations?limit=101").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest());

        verify(useCase, never()).getRecommendations(anyLong(), anyInt());
    }

    @Test
    void non_numeric_limit_is_400() throws Exception {
        mockMvc.perform(get("/api/jobs/recommendations?limit=abc").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void ai_server_failure_is_502() throws Exception {
        given(useCase.getRecommendations(7L, 20))
                .willThrow(new BusinessException(ErrorCode.AI_SERVER_ERROR, "AI 서버 오류(500): boom"));

        mockMvc.perform(get("/api/jobs/recommendations").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("AI_SERVER_ERROR"));
    }
}
