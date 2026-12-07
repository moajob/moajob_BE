package com.moajob.user.application.port.in;

import com.moajob.ai.application.port.out.AiProfile;

/**
 * 다른 도메인(job, resume, company)이 AI 서버에 보낼 회원 프로필을 얻는 입구.
 * 회원 정보 → AiProfile 변환은 user 도메인만 안다(CLAUDE.md 6장).
 */
public interface GetAiProfileUseCase {

    AiProfile getAiProfile(Long userId);
}
