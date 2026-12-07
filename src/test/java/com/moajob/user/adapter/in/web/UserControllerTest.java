package com.moajob.user.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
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
import com.moajob.user.application.port.in.GetMyInfoUseCase;
import com.moajob.user.application.port.in.GetMyInfoUseCase.MyInfo;
import com.moajob.user.application.port.in.SignUpUseCase;
import com.moajob.user.application.port.in.SignUpUseCase.SignUpResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class UserControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SignUpUseCase signUpUseCase;

    @MockitoBean
    GetMyInfoUseCase getMyInfoUseCase;

    @Test
    void sign_up_returns_201_with_id_and_nickname_without_token() throws Exception {
        given(signUpUseCase.signUp(any())).willReturn(new SignUpResult(1L, "환희"));

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"환희\",\"password\":\"password1!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nickname").value("환희"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void short_password_is_400_and_use_case_is_not_called() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"환희\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verify(signUpUseCase, never()).signUp(any());
    }

    @Test
    void password_with_space_is_400() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"환희\",\"password\":\"pass word1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicate_nickname_is_409() throws Exception {
        given(signUpUseCase.signUp(any())).willThrow(new BusinessException(ErrorCode.DUPLICATE_NICKNAME));

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"환희\",\"password\":\"password1!\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_NICKNAME"));
    }

    @Test
    void me_without_token_is_401_in_common_error_shape() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void me_uses_user_id_from_token_subject() throws Exception {
        given(getMyInfoUseCase.getMyInfo(7L)).willReturn(new MyInfo(7L, "환희"));

        mockMvc.perform(get("/api/users/me").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nickname").value("환희"));
    }
}
