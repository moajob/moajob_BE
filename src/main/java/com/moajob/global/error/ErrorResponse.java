package com.moajob.global.error;

/** 모든 에러 응답의 모양. AI 서버의 {"error": "..."} 와 달리 코드를 함께 내려 프론트가 분기할 수 있게 한다. */
public record ErrorResponse(String code, String message) {

    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(errorCode.name(), message);
    }
}
