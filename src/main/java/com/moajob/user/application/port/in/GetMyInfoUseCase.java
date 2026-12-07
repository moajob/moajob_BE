package com.moajob.user.application.port.in;

/** F-01 내 정보 조회. userId는 컨트롤러가 검증된 토큰에서 꺼내 넘긴다(요청 본문·경로에서 받지 않는다). */
public interface GetMyInfoUseCase {

    MyInfo getMyInfo(Long userId);

    record MyInfo(Long userId, String nickname) {
    }
}
