package com.moajob.portfolio.application.port.out;

import com.moajob.portfolio.domain.MyPortfolio;
import java.util.Optional;

public interface MyPortfolioRepositoryPort {

    Optional<MyPortfolio> findByUserId(Long userId);

    /** 회원당 하나. 있으면 덮어쓴다. */
    MyPortfolio save(MyPortfolio portfolio);

    void deleteByUserId(Long userId);
}
