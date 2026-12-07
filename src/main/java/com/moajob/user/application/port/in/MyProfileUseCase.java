package com.moajob.user.application.port.in;

import com.moajob.user.domain.Profile;

/** F-01 내 프로필 조회·수정. userId는 컨트롤러가 검증된 토큰에서 꺼내 넘긴다. */
public interface MyProfileUseCase {

    Profile getMyProfile(Long userId);

    /** 통째로 바꾼다(PUT). 비운 목록은 비운 대로 저장된다. */
    Profile updateMyProfile(Long userId, Profile profile);
}
