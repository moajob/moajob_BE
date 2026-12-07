package com.moajob.resume.application.port.out;

import com.moajob.resume.domain.MyResume;
import java.util.Optional;

public interface MyResumeRepositoryPort {

    Optional<MyResume> findByUserId(Long userId);

    /** 회원당 하나. 있으면 덮어쓴다. */
    MyResume save(MyResume resume);

    void deleteByUserId(Long userId);
}
