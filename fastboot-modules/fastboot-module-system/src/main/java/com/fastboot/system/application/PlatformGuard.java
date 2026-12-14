package com.fastboot.system.application;

import cn.dev33.satoken.stp.StpUtil;
import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.TenantSession;

public final class PlatformGuard {

    private PlatformGuard() {}

    public static void require() {
        Object flag = StpUtil.getSession().get(TenantSession.PLATFORM_ADMIN);
        if (!Boolean.TRUE.equals(flag)) {
            throw new BizException(403, "需要平台管理员");
        }
    }
}
