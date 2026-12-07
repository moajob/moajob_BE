package com.moajob.resume.adapter.in.web;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.resume.application.port.in.MyResumeUseCase;
import com.moajob.resume.domain.MyResume;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 내 이력서는 회원당 하나라 id 없이 /me로 다룬다. 본인 토큰으로만 접근하므로 남의 이력서에 닿을 길이 없다. */
@RestController
@RequestMapping("/api/resumes/me")
class MyResumeController {

    private final MyResumeUseCase myResumeUseCase;

    MyResumeController(MyResumeUseCase myResumeUseCase) {
        this.myResumeUseCase = myResumeUseCase;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    MyResumeResponse upload(@AuthenticationPrincipal Jwt jwt, @RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "빈 파일입니다.");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "파일을 읽을 수 없습니다.");
        }
        return MyResumeResponse.from(myResumeUseCase.upload(userId(jwt), file.getOriginalFilename(), content));
    }

    @GetMapping
    MyResumeResponse get(@AuthenticationPrincipal Jwt jwt) {
        return MyResumeResponse.from(myResumeUseCase.get(userId(jwt)));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt) {
        myResumeUseCase.delete(userId(jwt));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    /** truncated가 true면 AI가 30,000자에서 잘랐다는 뜻이라 FE가 안내를 띄운다. */
    record MyResumeResponse(String filename, String text, int chars, boolean truncated, Instant uploadedAt) {

        static MyResumeResponse from(MyResume r) {
            return new MyResumeResponse(r.filename(), r.text(), r.text().length(), r.truncated(), r.uploadedAt());
        }
    }
}
