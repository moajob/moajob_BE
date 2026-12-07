package com.moajob.company.application.port.in;

import java.util.List;

/** F-07 희망 기업 목록 수정. 목록을 통째로 바꾼다(순서가 우선순위). */
public interface WishCompanyUseCase {

    List<String> replaceWishCompanies(Long userId, List<String> companies);
}
