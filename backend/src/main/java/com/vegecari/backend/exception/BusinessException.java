package com.vegecari.backend.exception;

import lombok.Getter;

/**
 * 서비스에서 규칙에 어긋날 때 던지는 예외. GlobalExceptionHandler가 { code, message }로 바꿔 응답한다.
 * <pre>
 * throw new BusinessException(ErrorCode.REVIEW_ALREADY_EXISTS);
 * throw new BusinessException(ErrorCode.ORDER_OUT_OF_STOCK, "トマト の在庫は残り2個です。"); // 메시지 직접 지정
 * </pre>
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
