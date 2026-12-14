package com.fastboot.starter.tenant;

public final class TenantContext {

    private static final ThreadLocal<TenantRoute> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(TenantRoute route) {
        CURRENT.set(route);
    }

    public static TenantRoute route() {
        return CURRENT.get();
    }

    public static Long id() {
        TenantRoute route = CURRENT.get();
        return route == null ? null : route.tenantId();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
