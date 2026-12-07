package com.moajob.company.application.service;

import com.moajob.company.application.port.in.GetWishCompaniesUseCase;
import com.moajob.company.application.port.in.WishCompanyUseCase;
import com.moajob.company.application.port.out.WishCompanyRepositoryPort;
import com.moajob.company.domain.WishCompanies;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 희망 기업 목록만 다룬다. 회원의 AI 프로필(UserService)이 이 서비스를 쓰고, 준비도·계획(CompanyInsightService)은
 * 회원 프로필을 쓰므로, 둘을 한 서비스에 두면 서로를 주입받는 순환이 생긴다. 그래서 저장소만 의존하도록 나눴다.
 */
@Service
public class WishCompanyService implements GetWishCompaniesUseCase, WishCompanyUseCase {

    private final WishCompanyRepositoryPort repository;

    public WishCompanyService(WishCompanyRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getWishCompanies(Long userId) {
        return repository.find(userId).names();
    }

    @Override
    @Transactional
    public List<String> replaceWishCompanies(Long userId, List<String> companies) {
        return repository.save(userId, new WishCompanies(companies)).names();
    }
}
