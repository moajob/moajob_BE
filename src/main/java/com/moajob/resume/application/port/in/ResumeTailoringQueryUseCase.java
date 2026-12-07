package com.moajob.resume.application.port.in;

import com.moajob.resume.domain.ResumeTailoring;
import java.util.List;

/** 내 이력서 수정 기록 조회. 남의 기록은 있는지조차 알려 주지 않는다(404). */
public interface ResumeTailoringQueryUseCase {

    TailoringPage list(Long userId, int page, int size);

    ResumeTailoring get(Long userId, Long tailoringId);

    record TailoringPage(List<ResumeTailoring> items, int page, int size, long totalElements) {
    }
}
