package com.moajob.resume.application.port.in;

import com.moajob.resume.domain.ResumeTailoring;

/**
 * F-04 공고 맞춤 이력서 수정. AI(Claude)를 불러 수십 초 걸린다.
 * 응답 방식(동기 대기 / 작업 id 후 조회)이 정해지기 전이라 동기로 기다린다.
 */
public interface TailorResumeUseCase {

    int MAX_RESUME_LENGTH = 30_000;

    /** resumeText가 null이거나 비어 있으면 저장된 내 이력서를 쓴다. 둘 다 없으면 INVALID_REQUEST. */
    ResumeTailoring tailor(Long userId, String jobId, String resumeText);
}
