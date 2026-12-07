package com.moajob.portfolio.application.port.in;

import java.util.Optional;

/** 다른 도메인(희망 기업 준비 계획 등)이 올려 둔 내 포트폴리오 글을 참고 자료로 쓸 때. 없으면 빈 값(오류 아님). */
public interface FindMyPortfolioTextUseCase {

    Optional<String> findMyPortfolioText(Long userId);
}
