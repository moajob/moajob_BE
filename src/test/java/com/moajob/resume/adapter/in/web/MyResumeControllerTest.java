package com.moajob.resume.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.resume.application.port.in.MyResumeUseCase;
import com.moajob.resume.domain.MyResume;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MyResumeController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class MyResumeControllerTest {

    private static final MyResume SAVED =
            new MyResume(7L, "이력서.pdf", "환희 이력서", true, Instant.parse("2026-12-07T00:00:00Z"));

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    MyResumeUseCase useCase;

    @Test
    void upload_with_put_multipart_returns_extracted_text() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "이력서.pdf", "application/pdf", new byte[]{1, 2});
        given(useCase.upload(eq(7L), eq("이력서.pdf"), any())).willReturn(SAVED);

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/resumes/me").file(file).with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filename").value("이력서.pdf"))
                .andExpect(jsonPath("$.text").value("환희 이력서"))
                .andExpect(jsonPath("$.chars").value(6))
                .andExpect(jsonPath("$.truncated").value(true))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void missing_or_empty_file_is_400() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/resumes/me").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/resumes/me")
                        .file(new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]))
                        .with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest());
        verify(useCase, never()).upload(anyLong(), any(), any());
    }

    @Test
    void unreadable_file_message_from_ai_is_passed_through() throws Exception {
        given(useCase.upload(eq(7L), any(), any()))
                .willThrow(new BusinessException(ErrorCode.INVALID_REQUEST, "스캔한 PDF는 글자를 읽을 수 없습니다."));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/resumes/me")
                        .file(new MockMultipartFile("file", "scan.pdf", "application/pdf", new byte[]{1}))
                        .with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("스캔한 PDF는 글자를 읽을 수 없습니다."));
    }

    @Test
    void get_and_delete_use_token_user() throws Exception {
        given(useCase.get(7L)).willReturn(SAVED);

        mockMvc.perform(get("/api/resumes/me").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("환희 이력서"));
        mockMvc.perform(delete("/api/resumes/me").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isNoContent());
        verify(useCase).delete(7L);
    }

    @Test
    void without_token_is_401() throws Exception {
        mockMvc.perform(get("/api/resumes/me")).andExpect(status().isUnauthorized());
    }
}
