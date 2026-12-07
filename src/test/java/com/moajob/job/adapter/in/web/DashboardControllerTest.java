package com.moajob.job.adapter.in.web;

import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.job.application.port.in.GetDashboardUseCase;
import com.moajob.job.application.port.in.GetDashboardUseCase.Dashboard;
import com.moajob.job.application.port.in.GetDashboardUseCase.TargetCompany;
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

@WebMvcTest(DashboardController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class DashboardControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GetDashboardUseCase useCase;

    @Test
    void dashboard_matches_frontend_dashboard_dto() throws Exception {
        RecommendedJob job = new RecommendedJob("jumpit#1", "백엔드 개발자", "당근", "서울", "신입",
                Instant.parse("2026-12-10T14:59:59Z"), "점핏", null, 85, List.of("Java"), List.of(), false, null);
        given(useCase.getDashboard(7L)).willReturn(new Dashboard("환희", 3, List.of(job), List.of(job),
                Set.of("jumpit#1"), List.of(new TargetCompany("당근", 2, 64))));

        mockMvc.perform(get("/api/dashboard").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userName").value("환희"))
                .andExpect(jsonPath("$.newJobCount").value(3))
                .andExpect(jsonPath("$.todayJobs[0].id").value("jumpit#1"))
                .andExpect(jsonPath("$.todayJobs[0].fitScore").value(85))
                .andExpect(jsonPath("$.todayJobs[0].saved").value(true))
                .andExpect(jsonPath("$.closingJobs[0].deadline").value("2026-12-10T14:59:59Z"))
                .andExpect(jsonPath("$.targetCompanies[0].id").value("당근"))
                .andExpect(jsonPath("$.targetCompanies[0].name").value("당근"))
                .andExpect(jsonPath("$.targetCompanies[0].newPostings").value(2))
                .andExpect(jsonPath("$.targetCompanies[0].readiness").value(64));
    }

    @Test
    void without_token_is_401() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void ai_server_failure_is_502() throws Exception {
        given(useCase.getDashboard(7L)).willThrow(new BusinessException(ErrorCode.AI_SERVER_ERROR, "AI 서버 오류"));

        mockMvc.perform(get("/api/dashboard").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("AI_SERVER_ERROR"));
    }
}
