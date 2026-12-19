package com.vegecari.backend.exception;

/** 오류 응답 본문: { "code": "REVIEW_ALREADY_EXISTS", "message": "..." } (frontend/README.md 계약) */
public record ErrorResponse(String code, String message) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return new ErrorResponse(errorCode.name(), errorCode.getMessage());
    }

    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return new ErrorResponse(errorCode.name(), message);
    }
}
