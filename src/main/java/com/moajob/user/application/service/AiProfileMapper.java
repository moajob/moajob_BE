package com.moajob.user.application.service;

import com.moajob.ai.application.port.out.AiProfile;
import com.moajob.user.domain.User;
import java.util.List;

/**
 * 회원 → AI 서버 Profile 변환. 프로필(기술 스택, 경력, 희망 직무·지역, 희망 기업)이 아직 없어서
 * 닉네임만 채우고 나머지는 비워 보낸다. 프로필 기능을 만들면 이 클래스만 고치면 된다.
 */
final class AiProfileMapper {

    private AiProfileMapper() {
    }

    static AiProfile toAiProfile(User user) {
        return new AiProfile(user.nickname(), List.of(), 0, List.of(), List.of(), List.of());
    }
}
