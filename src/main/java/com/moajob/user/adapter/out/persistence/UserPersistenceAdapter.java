package com.moajob.user.adapter.out.persistence;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.user.application.port.out.UserRepositoryPort;
import com.moajob.user.domain.User;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
class UserPersistenceAdapter implements UserRepositoryPort {

    private final UserJpaRepository jpaRepository;

    UserPersistenceAdapter(UserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsByNickname(String nickname) {
        return jpaRepository.existsByNickname(nickname);
    }

    @Override
    public Optional<User> findByNickname(String nickname) {
        return jpaRepository.findByNickname(nickname).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findById(Long id) {
        return jpaRepository.findById(id).map(UserJpaEntity::toDomain);
    }

    @Override
    public User save(User user) {
        if (user.id() != null) {
            // 이미 있는 회원이면 새 행을 만들지 않고 그 행을 고친다. 트랜잭션이 끝날 때 변경 감지로 UPDATE된다.
            UserJpaEntity entity = jpaRepository.findById(user.id())
                    .orElseThrow(() -> new IllegalStateException("user not found: " + user.id()));
            entity.update(user);
            return entity.toDomain();
        }
        try {
            // flush해야 유니크 제약 위반이 여기서 터진다. 안 하면 커밋 시점에 터져 500으로 나간다.
            return jpaRepository.saveAndFlush(UserJpaEntity.from(user)).toDomain();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME, ErrorCode.DUPLICATE_NICKNAME.defaultMessage(), e);
        }
    }
}
