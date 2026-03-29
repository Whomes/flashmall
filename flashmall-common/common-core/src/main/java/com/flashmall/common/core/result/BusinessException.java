package com.flashmall.common.core.result;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        this(500, message);
    }

    // 通用业务异常
    public static BusinessException of(String message) {
        return new BusinessException(500, message);
    }

    public static BusinessException of(int code, String message) {
        return new BusinessException(code, message);
    }
}
