package com.moajob.portfolio.application.port.in;

import com.moajob.portfolio.domain.MyPortfolio;

/** F-05 내 포트폴리오 파일 업로드·조회·삭제. 본인 것만 다룬다(userId는 토큰에서). */
public interface MyPortfolioUseCase {

    /** 파일에서 글을 뽑아 내 포트폴리오로 저장한다. 이미 있으면 바꿔 끼운다. */
    MyPortfolio upload(Long userId, String filename, byte[] content);

    /** 없으면 NOT_FOUND. */
    MyPortfolio get(Long userId);

    /** 없어도 오류 없이 끝난다. */
    void delete(Long userId);
}
