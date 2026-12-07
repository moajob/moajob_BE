package com.moajob.company.adapter.out.persistence;

import com.moajob.company.application.port.out.WishCompanyRepositoryPort;
import com.moajob.company.domain.WishCompanies;
import org.springframework.stereotype.Component;

@Component
class WishCompanyPersistenceAdapter implements WishCompanyRepositoryPort {

    private final WishCompaniesJpaRepository jpaRepository;

    WishCompanyPersistenceAdapter(WishCompaniesJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public WishCompanies find(Long userId) {
        return jpaRepository.findById(userId)
                .map(e -> new WishCompanies(e.companies()))
                .orElseGet(WishCompanies::empty);
    }

    // 서비스의 트랜잭션 안에서 불린다. 있으면 고치고(변경 감지), 없으면 새로 넣는다.
    @Override
    public WishCompanies save(Long userId, WishCompanies companies) {
        jpaRepository.findById(userId).ifPresentOrElse(
                e -> e.replace(companies.names()),
                () -> jpaRepository.save(new WishCompaniesJpaEntity(userId, companies.names())));
        return companies;
    }
}
