package com.moajob.company.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.company.application.port.in.CompanyPlanUseCase;
import com.moajob.company.application.port.in.CompanyPlanUseCase.PlanPage;
import com.moajob.company.application.port.in.CompanyReadinessUseCase;
import com.moajob.company.application.port.in.GetWishCompaniesUseCase;
import com.moajob.company.application.port.in.WishCompanyUseCase;
import com.moajob.company.domain.CompanyOverview;
import com.moajob.company.domain.CompanyPlan;
import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CompanyController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class CompanyControllerTest {

    private static final CompanyPlan PLAN = new CompanyPlan(3L, 7L, "당근", 64,
            List.of(new CompanyOverview.TopSkill("AWS", 8, 0.67, true)), List.of("Kotlin"),
            new CompanyPlan.Plan("요약", List.of(new CompanyPlan.Gap("Kotlin", "이유", "high")),
                    List.of(new CompanyPlan.Step("Kotlin 기초", "내용", 2)), List.of(), List.of(), List.of()),
            Instant.parse("2026-12-07T00:00:00Z"));

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GetWishCompaniesUseCase getWishes;

    @MockitoBean
    WishCompanyUseCase wishUseCase;

    @MockitoBean
    CompanyReadinessUseCase readinessUseCase;

    @MockitoBean
    CompanyPlanUseCase planUseCase;

    @Test
    void replace_and_get_wishes() throws Exception {
        given(wishUseCase.replaceWishCompanies(7L, List.of("당근", "토스"))).willReturn(List.of("당근", "토스"));
        given(getWishes.getWishCompanies(7L)).willReturn(List.of("당근", "토스"));

        mockMvc.perform(put("/api/companies/wishes").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"companies\":[\"당근\",\"토스\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companies[1]").value("토스"));
        mockMvc.perform(get("/api/companies/wishes").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(jsonPath("$.companies[0]").value("당근"));
    }

    @Test
    void eleven_or_blank_wishes_are_400() throws Exception {
        String eleven = IntStream.range(0, 11).mapToObj(i -> "\"c" + i + "\"").collect(Collectors.joining(","));
        for (String body : new String[]{"{\"companies\":[" + eleven + "]}", "{\"companies\":[\" \"]}", "{}"}) {
            mockMvc.perform(put("/api/companies/wishes").with(jwt().jwt(j -> j.subject("7")))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verify(wishUseCase, never()).replaceWishCompanies(anyLong(), any());
    }

    @Test
    void readiness_cards() throws Exception {
        given(readinessUseCase.getReadiness(7L)).willReturn(List.of(new CompanyOverview("당근", 12, 9, 2, 64,
                List.of(new CompanyOverview.TopSkill("AWS", 8, 0.67, true)), List.of("Kotlin"),
                List.of(new CompanyOverview.SampleJob("gh#daangn#1", "백엔드", "https://x.example")))));

        mockMvc.perform(get("/api/companies/readiness").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companies[0].readiness").value(64))
                .andExpect(jsonPath("$.companies[0].topSkills[0].ratio").value(0.67))
                .andExpect(jsonPath("$.companies[0].sampleJobs[0].id").value("gh#daangn#1"));
    }

    @Test
    void create_plan_is_201_and_company_without_postings_message_passes_through() throws Exception {
        given(planUseCase.createPlan(7L, "당근")).willReturn(PLAN);
        given(planUseCase.createPlan(7L, "없는회사"))
                .willThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "'없는회사' 회사의 공고가 아직 없습니다."));

        mockMvc.perform(post("/api/companies/plans").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"company\":\"당근\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.plan.gaps[0].priority").value("high"))
                .andExpect(jsonPath("$.plan.learningPlan[0].weeks").value(2))
                .andExpect(jsonPath("$.userId").doesNotExist());
        mockMvc.perform(post("/api/companies/plans").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"company\":\"없는회사\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'없는회사' 회사의 공고가 아직 없습니다."));
        mockMvc.perform(post("/api/companies/plans").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"company\":\"\"}"))
                .andExpect(status().isBadRequest());
        verify(planUseCase, never()).createPlan(anyLong(), org.mockito.ArgumentMatchers.eq(""));
    }

    @Test
    void plan_list_hides_plan_body_and_detail_404_for_others() throws Exception {
        given(planUseCase.list(7L, 0, 20)).willReturn(new PlanPage(List.of(PLAN), 0, 20, 1));
        given(planUseCase.get(7L, 99L)).willThrow(new BusinessException(ErrorCode.NOT_FOUND, "없음"));

        mockMvc.perform(get("/api/companies/plans").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].company").value("당근"))
                .andExpect(jsonPath("$.items[0].plan").doesNotExist());
        mockMvc.perform(get("/api/companies/plans/99").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/companies/readiness")).andExpect(status().isUnauthorized());
    }
}
