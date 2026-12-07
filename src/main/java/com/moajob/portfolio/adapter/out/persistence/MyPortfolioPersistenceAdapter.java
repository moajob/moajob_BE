package com.moajob.portfolio.adapter.out.persistence;

import com.moajob.portfolio.application.port.out.MyPortfolioRepositoryPort;
import com.moajob.portfolio.domain.MyPortfolio;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class MyPortfolioPersistenceAdapter implements MyPortfolioRepositoryPort {

    private final MyPortfolioJpaRepository jpaRepository;

    MyPortfolioPersistenceAdapter(MyPortfolioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<MyPortfolio> findByUserId(Long userId) {
        return jpaRepository.findById(userId).map(MyPortfolioJpaEntity::toDomain);
    }

    // 서비스는 AI 호출 때문에 트랜잭션을 열지 않으므로, 찾기와 바꿔 끼우기를 여기서 한 트랜잭션으로 묶는다.
    @Override
    @Transactional
    public MyPortfolio save(MyPortfolio portfolio) {
        MyPortfolioJpaEntity entity = jpaRepository.findById(portfolio.userId())
                .map(existing -> {
                    existing.replaceWith(portfolio);
                    return existing;
                })
                .orElseGet(() -> jpaRepository.save(MyPortfolioJpaEntity.from(portfolio)));
        return entity.toDomain();
    }

    @Override
    public void deleteByUserId(Long userId) {
        jpaRepository.deleteById(userId);
    }
}
