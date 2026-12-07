package com.moajob.user.adapter.in.web;

import com.moajob.user.application.port.in.MyProfileUseCase;
import com.moajob.user.domain.Profile;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
@RequestMapping("/api/users/me/profile")
class ProfileController {

    private final MyProfileUseCase myProfileUseCase;

    ProfileController(MyProfileUseCase myProfileUseCase) {
        this.myProfileUseCase = myProfileUseCase;
    }

    @GetMapping
    ProfileBody get(@AuthenticationPrincipal Jwt jwt) {
        return ProfileBody.from(myProfileUseCase.getMyProfile(userId(jwt)));
    }

    @PutMapping
    ProfileBody update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileBody body) {
        return ProfileBody.from(myProfileUseCase.updateMyProfile(userId(jwt), body.toDomain()));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    /** 요청과 응답이 같은 모양이다. 규칙은 도메인 Profile과 같게 맞춰, 도메인 예외(500)까지 가기 전에 400으로 막는다. */
    record ProfileBody(
            @NotNull @Size(max = Profile.MAX_ITEMS) List<@NotBlank @Size(max = Profile.MAX_ITEM_LENGTH) String> skills,
            @NotNull @Min(0) @Max(Profile.MAX_YEARS) Integer years,
            @NotNull @Size(max = Profile.MAX_ITEMS) List<@NotBlank @Size(max = Profile.MAX_ITEM_LENGTH) String> desiredRoles,
            @NotNull @Size(max = Profile.MAX_ITEMS) List<@NotBlank @Size(max = Profile.MAX_ITEM_LENGTH) String> locations) {

        Profile toDomain() {
            return new Profile(skills, years, desiredRoles, locations);
        }

        static ProfileBody from(Profile p) {
            return new ProfileBody(p.skills(), p.years(), p.desiredRoles(), p.locations());
        }
    }
}
