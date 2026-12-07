package com.moajob.company.application.port.out;

import com.moajob.company.domain.WishCompanies;

public interface WishCompanyRepositoryPort {

    /** 저장한 적이 없으면 빈 목록. */
    WishCompanies find(Long userId);

    WishCompanies save(Long userId, WishCompanies companies);
}
