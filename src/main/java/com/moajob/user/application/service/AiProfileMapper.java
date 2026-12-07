package com.moajob.user.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.user.domain.Profile;
import com.moajob.user.domain.User;
import java.util.List;

/** 회원 → AI 서버 Profile 변환. 희망 기업은 company 도메인에 있어 호출하는 쪽이 넘겨 준다. */
final class AiProfileMapper {

    private AiProfileMapper() {
    }

    static AiProfile toAiProfile(User user, List<String> wishCompanies) {
        Profile p = user.profile();
        return new AiProfile(user.nickname(), p.skills(), p.years(), p.desiredRoles(), p.locations(),
                List.copyOf(wishCompanies));
    }
}
