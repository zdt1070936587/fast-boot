package com.fastboot.common.api;

/**
 * 统一响应。成功时 code 为 0，失败时 code 与 HTTP 状态一致。
 */
public record R<T>(int code, String message, T data) {

    public static <T> R<T> ok(T data) {
        return new R<>(0, "ok", data);
    }

    public static R<Void> fail(int code, String message) {
        return new R<>(code, message, null);
    }
}
