package com.fastboot.starter.tenant;

import com.fastboot.common.error.BizException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TenantJdbcUrls {

    private static final Pattern URL = Pattern.compile("^(jdbc:postgresql://[^/]+/)([^?]+)(\\?.*)?$");

    private TenantJdbcUrls() {}

    public static String withDatabase(String platformUrl, String database) {
        String name = PhysicalNames.requireDatabase(database);
        if (platformUrl == null) {
            throw new BizException(500, "无法解析平台 JDBC URL");
        }
        Matcher matcher = URL.matcher(platformUrl);
        if (!matcher.matches()) {
            throw new BizException(500, "无法解析平台 JDBC URL");
        }
        String query = matcher.group(3) == null ? "" : matcher.group(3);
        return matcher.group(1) + name + query;
    }
}
