package com.fastboot.starter.tenant;

public final class TenantRouteCodec {

    private TenantRouteCodec() {}

    public static String encode(TenantRoute route) {
        return route.tenantId()
                + "|"
                + route.code()
                + "|"
                + route.mode().name()
                + "|"
                + empty(route.schemaName())
                + "|"
                + empty(route.datasourceKey());
    }

    public static TenantRoute decode(String raw) {
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 5) {
            throw new IllegalArgumentException("无法解析租户路由");
        }
        return new TenantRoute(
                Long.parseLong(parts[0]),
                parts[1],
                IsolationMode.valueOf(parts[2]),
                blankToNull(parts[3]),
                blankToNull(parts[4]));
    }

    private static String empty(String value) {
        return value == null ? "" : value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
