package com.moajob.notification.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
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
import com.moajob.notification.application.port.in.NotificationSettingUseCase;
import com.moajob.notification.domain.NotificationSetting;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(NotificationController.class)
@Import({SecurityConfig.class, JwtConfig.class})
class NotificationControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    NotificationSettingUseCase useCase;

    @Test
    void get_and_update_settings() throws Exception {
        given(useCase.get(7L)).willReturn(NotificationSetting.defaultFor(7L));
        given(useCase.update(7L, "me@example.com", true, List.of(1, 3)))
                .willReturn(new NotificationSetting(7L, "me@example.com", true, List.of(3, 1)));

        mockMvc.perform(get("/api/notifications/settings").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.daysBefore[0]").value(3));
        mockMvc.perform(put("/api/notifications/settings").with(jwt().jwt(j -> j.subject("7")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"me@example.com\",\"enabled\":true,\"daysBefore\":[1,3]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daysBefore[0]").value(3))
                .andExpect(jsonPath("$.userId").doesNotExist());
    }

    @Test
    void invalid_days_or_missing_enabled_is_400() throws Exception {
        for (String body : new String[]{
                "{\"enabled\":true,\"daysBefore\":[15]}",
                "{\"enabled\":true,\"daysBefore\":[]}",
                "{\"daysBefore\":[3]}"}) {
            mockMvc.perform(put("/api/notifications/settings").with(jwt().jwt(j -> j.subject("7")))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verify(useCase, never()).update(anyLong(), any(), anyBoolean(), any());
        mockMvc.perform(get("/api/notifications/settings")).andExpect(status().isUnauthorized());
    }
}
