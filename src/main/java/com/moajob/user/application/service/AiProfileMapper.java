package com.moajob.user.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.user.domain.Profile;
import com.moajob.user.domain.User;
import java.util.List;

/** 회원 → AI 서버 Profile 변환. 희망 기업(wish_companies)은 F-07을 만들면 채운다. */
final class AiProfileMapper {

    private AiProfileMapper() {
    }

    static AiProfile toAiProfile(User user) {
        Profile p = user.profile();
        return new AiProfile(user.nickname(), p.skills(), p.years(), p.desiredRoles(), p.locations(), List.of());
    }
}
