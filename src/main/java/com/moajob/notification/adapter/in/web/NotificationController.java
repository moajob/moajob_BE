package com.moajob.notification.adapter.in.web;

import com.moajob.notification.application.port.in.NotificationSettingUseCase;
import com.moajob.notification.domain.NotificationSetting;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications/settings")
class NotificationController {

    private final NotificationSettingUseCase settingUseCase;

    NotificationController(NotificationSettingUseCase settingUseCase) {
        this.settingUseCase = settingUseCase;
    }

    @GetMapping
    SettingBody get(@AuthenticationPrincipal Jwt jwt) {
        return SettingBody.from(settingUseCase.get(userId(jwt)));
    }

    @PutMapping
    SettingBody update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SettingBody body) {
        return SettingBody.from(settingUseCase.update(userId(jwt), body.email(), body.enabled(), body.daysBefore()));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    /** 요청과 응답이 같은 모양. 형식 검사는 도메인(NotificationSetting)에서 한 번 더 한다. */
    record SettingBody(
            @Size(max = NotificationSetting.MAX_EMAIL_LENGTH) String email,
            @NotNull Boolean enabled,
            @NotNull
            @Size(min = 1, max = NotificationSetting.MAX_DAY_OPTIONS)
            List<@NotNull @Min(0) @Max(NotificationSetting.MAX_DAYS_BEFORE) Integer> daysBefore) {

        static SettingBody from(NotificationSetting s) {
            return new SettingBody(s.email(), s.enabled(), s.daysBefore());
        }
    }
}
