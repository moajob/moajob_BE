package com.moajob.resume.adapter.out.persistence;

import com.moajob.resume.application.port.out.MyResumeRepositoryPort;
import com.moajob.resume.domain.MyResume;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class MyResumePersistenceAdapter implements MyResumeRepositoryPort {

    private final MyResumeJpaRepository jpaRepository;

    MyResumePersistenceAdapter(MyResumeJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<MyResume> findByUserId(Long userId) {
        return jpaRepository.findById(userId).map(MyResumeJpaEntity::toDomain);
    }

    // 서비스는 AI 호출 때문에 트랜잭션을 열지 않으므로, 찾기와 바꿔 끼우기를 여기서 한 트랜잭션으로 묶는다.
    @Override
    @Transactional
    public MyResume save(MyResume resume) {
        MyResumeJpaEntity entity = jpaRepository.findById(resume.userId())
                .map(existing -> {
                    existing.replaceWith(resume);
                    return existing;
                })
                .orElseGet(() -> jpaRepository.save(MyResumeJpaEntity.from(resume)));
        return entity.toDomain();
    }

    @Override
    public void deleteByUserId(Long userId) {
        jpaRepository.deleteById(userId);
    }
}
