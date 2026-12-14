package com.fastboot.auth.application;

import com.fastboot.common.error.BizException;

public final class LoginIds {

    private LoginIds() {}

    public static String format(long tenantId, long userId) {
        return tenantId + ":" + userId;
    }

    public static long userId(String loginId) {
        int index = loginId.indexOf(':');
        if (index < 0 || index == loginId.length() - 1) {
            throw new BizException(401, "登录态不合法");
        }
        return Long.parseLong(loginId.substring(index + 1));
    }
}
