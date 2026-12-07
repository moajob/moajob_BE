package com.moajob.company.application.port.in;

import java.util.List;

/** 다른 도메인(회원의 AI 프로필 등)이 희망 기업 이름을 읽을 때 쓴다. 없으면 빈 목록. */
public interface GetWishCompaniesUseCase {

    List<String> getWishCompanies(Long userId);
}
