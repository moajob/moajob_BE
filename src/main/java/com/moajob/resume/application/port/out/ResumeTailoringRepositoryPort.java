package com.moajob.resume.application.port.out;

import com.moajob.resume.domain.ResumeTailoring;
import java.util.List;
import java.util.Optional;

public interface ResumeTailoringRepositoryPort {

    ResumeTailoring save(ResumeTailoring tailoring);

    Optional<ResumeTailoring> findById(Long id);

    /** 최신순. page는 0부터. */
    List<ResumeTailoring> findByUserId(Long userId, int page, int size);

    long countByUserId(Long userId);
}
