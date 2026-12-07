package com.moajob.resume.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.resume.application.port.in.ResumeTailoringQueryUseCase;
import com.moajob.resume.application.port.in.ResumeTailoringQueryUseCase.TailoringPage;
import com.moajob.resume.application.port.in.TailorResumeUseCase;
import com.moajob.resume.domain.ResumeTailoring;
import com.moajob.resume.domain.ResumeTailoring.ResumeChange;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ResumeController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class ResumeControllerTest {

    private static final ResumeTailoring RESULT = new ResumeTailoring(10L, 7L, "jumpit#1", "백엔드 개발자", "당근",
            "# 수정본", List.of(new ResumeChange("프로젝트", "원문", "수정문", "이유")), List.of("Java"),
            List.of("Kubernetes"), List.of("Kafka"), Instant.parse("2026-12-07T00:00:00Z"));

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TailorResumeUseCase tailorUseCase;

    @MockitoBean
    ResumeTailoringQueryUseCase queryUseCase;

    @Test
    void tailor_returns_201_with_full_result_including_unverified_skills() throws Exception {
        given(tailorUseCase.tailor(7L, "jumpit#1", "이력서 본문")).willReturn(RESULT);

        mockMvc.perform(post("/api/resumes/tailorings").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"jumpit#1\",\"resumeText\":\"이력서 본문\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.tailoredResume").value("# 수정본"))
                .andExpect(jsonPath("$.changes[0].after").value("수정문"))
                .andExpect(jsonPath("$.unverifiedSkills[0]").value("Kafka"))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void missing_job_or_too_long_resume_is_400() throws Exception {
        String tooLong = "a".repeat(TailorResumeUseCase.MAX_RESUME_LENGTH + 1);
        for (String body : new String[]{
                "{\"jobId\":\"\",\"resumeText\":\"이력서\"}",
                "{\"jobId\":\"jumpit#1\",\"resumeText\":\"" + tooLong + "\"}"}) {
            mockMvc.perform(post("/api/resumes/tailorings").with(jwt().jwt(j -> j.subject("7")))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verify(tailorUseCase, never()).tailor(anyLong(), any(), any());
    }

    @Test
    void resume_text_can_be_omitted_to_use_stored_resume() throws Exception {
        given(tailorUseCase.tailor(7L, "jumpit#1", null)).willReturn(RESULT);

        mockMvc.perform(post("/api/resumes/tailorings").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"jobId\":\"jumpit#1\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void list_hides_resume_body() throws Exception {
        given(queryUseCase.list(7L, 0, 20)).willReturn(new TailoringPage(List.of(RESULT), 0, 20, 1));

        mockMvc.perform(get("/api/resumes/tailorings").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(10))
                .andExpect(jsonPath("$.items[0].jobTitle").value("백엔드 개발자"))
                .andExpect(jsonPath("$.items[0].tailoredResume").doesNotExist())
                .andExpect(jsonPath("$.items[0].changes").doesNotExist())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void detail_of_missing_or_others_is_404() throws Exception {
        given(queryUseCase.get(7L, 99L)).willThrow(new BusinessException(ErrorCode.NOT_FOUND, "없음"));

        mockMvc.perform(get("/api/resumes/tailorings/99").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void without_token_is_401() throws Exception {
        mockMvc.perform(get("/api/resumes/tailorings")).andExpect(status().isUnauthorized());
    }
}
