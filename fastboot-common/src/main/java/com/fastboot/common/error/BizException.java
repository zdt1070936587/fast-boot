package com.fastboot.common.error;

/** 可直接返回给调用方的业务错误。status 同时作为响应体 code。 */
public class BizException extends RuntimeException {

    private final int status;

    public BizException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
