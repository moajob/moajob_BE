package com.moajob.portfolio.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 회원이 올린 "내 포트폴리오"(파일에서 뽑은 글). 회원당 하나이며 새로 올리면 바꿔 끼운다.
 * 원본 파일은 저장하지 않는다(필요한 건 글뿐이고, 개인정보를 적게 들고 있으려는 것). 내 이력서와 같은 규칙이다.
 */
public record MyPortfolio(Long userId, String filename, String text, boolean truncated, Instant uploadedAt) {

    public static final int MAX_FILENAME_LENGTH = 200;

    public MyPortfolio {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(uploadedAt, "uploadedAt");
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("portfolio text must not be blank");
        }
        filename = cleanFilename(filename);
    }

    /** 브라우저에 따라 경로째 오는 파일명(C:\\fakepath\\a.pdf)을 이름만 남기고, 너무 길면 자른다. */
    static String cleanFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "portfolio";
        }
        String name = filename.substring(Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\')) + 1).strip();
        if (name.isEmpty()) {
            return "portfolio";
        }
        return name.length() > MAX_FILENAME_LENGTH ? name.substring(0, MAX_FILENAME_LENGTH) : name;
    }
}
