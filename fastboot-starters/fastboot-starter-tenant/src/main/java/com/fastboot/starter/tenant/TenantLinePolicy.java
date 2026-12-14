package com.fastboot.starter.tenant;

import java.util.List;
import java.util.Locale;

public final class TenantLinePolicy {

    private TenantLinePolicy() {}

    /**
     * 控制表始终跳过。没有路由时不跳过，让 SQL 改写失败，避免漏掉 tenant_id。
     * SCHEMA 和 DATABASE 已经物理隔离，不再追加 tenant_id。
     */
    public static boolean ignore(TenantRoute route, String tableName, List<String> ignoreTables) {
        if (ignoreTables != null && ignoreTables.contains(normalize(tableName))) {
            return true;
        }
        return route != null && route.mode() != IsolationMode.COLUMN;
    }

    public static String normalize(String tableName) {
        String name = tableName.replace("\"", "").toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1) : name;
    }
}
