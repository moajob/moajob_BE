package com.moajob.user.application.port.out;

import com.moajob.user.domain.User;
import java.util.Optional;

/** 서비스가 필요한 저장 기능만 정한다. JPA인지 아닌지는 어댑터가 정한다. */
public interface UserRepositoryPort {

    boolean existsByNickname(String nickname);

    Optional<User> findByNickname(String nickname);

    Optional<User> findById(Long id);

    /** 동시에 같은 닉네임으로 가입하면 DUPLICATE_NICKNAME BusinessException을 던진다. */
    User save(User user);
}
