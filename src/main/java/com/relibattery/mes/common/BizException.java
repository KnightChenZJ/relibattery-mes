package com.relibattery.mes.common;

/**
 * 业务异常，统一由 GlobalExceptionHandler 转为 JSON 响应。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(400, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
