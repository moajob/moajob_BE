package com.moajob.resume.application.port.in;

import com.moajob.resume.domain.MyResume;

/** F-01 내 이력서 파일 업로드·조회·삭제. 본인 것만 다룬다(userId는 토큰에서). */
public interface MyResumeUseCase {

    /** 파일에서 글을 뽑아 내 이력서로 저장한다. 이미 있으면 바꿔 끼운다. */
    MyResume upload(Long userId, String filename, byte[] content);

    /** 없으면 NOT_FOUND. */
    MyResume get(Long userId);

    /** 없어도 오류 없이 끝난다(지운 결과는 같다). */
    void delete(Long userId);
}
