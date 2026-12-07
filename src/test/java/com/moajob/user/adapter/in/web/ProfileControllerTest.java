package com.moajob.user.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moajob.global.security.JwtConfig;
import com.moajob.global.security.SecurityConfig;
import com.moajob.user.application.port.in.MyProfileUseCase;
import com.moajob.user.domain.Profile;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProfileController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class ProfileControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    MyProfileUseCase useCase;

    private final Profile profile = new Profile(List.of("Java"), 2, List.of("백엔드"), List.of("서울"));

    @Test
    void get_returns_profile_of_token_user() throws Exception {
        given(useCase.getMyProfile(7L)).willReturn(profile);

        mockMvc.perform(get("/api/users/me/profile").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.years").value(2))
                .andExpect(jsonPath("$.desiredRoles[0]").value("백엔드"))
                .andExpect(jsonPath("$.locations[0]").value("서울"));
    }

    @Test
    void put_replaces_profile() throws Exception {
        given(useCase.updateMyProfile(eq(7L), any())).willReturn(profile);

        mockMvc.perform(put("/api/users/me/profile").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skills\":[\"Java\"],\"years\":2,\"desiredRoles\":[\"백엔드\"],\"locations\":[\"서울\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.years").value(2));

        verify(useCase).updateMyProfile(7L, profile);
    }

    @Test
    void invalid_profile_is_400_before_reaching_use_case() throws Exception {
        String[] bad = {
                "{\"skills\":[\"Java\"],\"years\":51,\"desiredRoles\":[],\"locations\":[]}",
                "{\"skills\":[\"\"],\"years\":1,\"desiredRoles\":[],\"locations\":[]}",
                "{\"skills\":[\"" + "x".repeat(51) + "\"],\"years\":1,\"desiredRoles\":[],\"locations\":[]}",
                "{\"skills\":[\"Java\"],\"desiredRoles\":[],\"locations\":[]}",
        };
        for (String body : bad) {
            mockMvc.perform(put("/api/users/me/profile").with(jwt().jwt(j -> j.subject("7")))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
        verify(useCase, never()).updateMyProfile(anyLong(), any());
    }

    @Test
    void without_token_is_401() throws Exception {
        mockMvc.perform(get("/api/users/me/profile")).andExpect(status().isUnauthorized());
    }
}
