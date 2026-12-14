package com.fastboot.starter.tenant;

import cn.dev33.satoken.stp.StpUtil;
import com.fastboot.common.error.BizException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

public final class TenantWebInterceptor implements HandlerInterceptor {

    private final TenantRouteLookup lookup;

    public TenantWebInterceptor(TenantRouteLookup lookup) {
        this.lookup = lookup;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (loggedIn()) {
            Object tenantCode = StpUtil.getSession().get(TenantSession.TENANT_CODE);
            if (!(tenantCode instanceof String code) || code.isBlank()) {
                throw new BizException(401, "登录态缺少租户");
            }
            String header = request.getHeader(TenantHeaders.CODE);
            if (header != null && !header.isBlank() && !header.equals(code)) {
                throw new BizException(403, "租户与登录态不一致");
            }
            TenantContext.set(lookup.requireByCode(code));
            return true;
        }
        String header = request.getHeader(TenantHeaders.CODE);
        if (header != null && !header.isBlank()) {
            TenantContext.set(lookup.requireByCode(header.trim()));
        }
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }

    private static boolean loggedIn() {
        try {
            return StpUtil.isLogin();
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
