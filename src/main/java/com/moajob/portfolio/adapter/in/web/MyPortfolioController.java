package com.moajob.portfolio.adapter.in.web;

import com.moajob.global.error.BusinessException;
import com.moajob.global.error.ErrorCode;
import com.moajob.portfolio.application.port.in.MyPortfolioUseCase;
import com.moajob.portfolio.domain.MyPortfolio;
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

/** 내 포트폴리오는 회원당 하나라 id 없이 /me로 다룬다. 본인 토큰으로만 접근한다. */
@RestController
@RequestMapping("/api/portfolios/me")
class MyPortfolioController {

    private final MyPortfolioUseCase myPortfolioUseCase;

    MyPortfolioController(MyPortfolioUseCase myPortfolioUseCase) {
        this.myPortfolioUseCase = myPortfolioUseCase;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    MyPortfolioResponse upload(@AuthenticationPrincipal Jwt jwt, @RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "빈 파일입니다.");
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "파일을 읽을 수 없습니다.");
        }
        return MyPortfolioResponse.from(myPortfolioUseCase.upload(userId(jwt), file.getOriginalFilename(), content));
    }

    @GetMapping
    MyPortfolioResponse get(@AuthenticationPrincipal Jwt jwt) {
        return MyPortfolioResponse.from(myPortfolioUseCase.get(userId(jwt)));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt) {
        myPortfolioUseCase.delete(userId(jwt));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    /** truncated가 true면 AI가 30,000자에서 잘랐다는 뜻이라 FE가 안내를 띄운다. */
    record MyPortfolioResponse(String filename, String text, int chars, boolean truncated, Instant uploadedAt) {

        static MyPortfolioResponse from(MyPortfolio p) {
            return new MyPortfolioResponse(p.filename(), p.text(), p.text().length(), p.truncated(), p.uploadedAt());
        }
    }
}
