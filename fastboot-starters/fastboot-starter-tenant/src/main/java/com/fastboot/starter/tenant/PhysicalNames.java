package com.fastboot.starter.tenant;

import com.fastboot.common.error.BizException;
import java.util.Set;
import java.util.regex.Pattern;

/** 租户编码和物理名字只允许安全标识符，避免拼进 DDL。 */
public final class PhysicalNames {

    public static final Pattern CODE = Pattern.compile("[a-z][a-z0-9_]{1,30}");
    private static final Pattern SCHEMA = Pattern.compile("t_[a-z][a-z0-9_]{1,30}");
    private static final Pattern DATABASE = Pattern.compile("fb_[a-z][a-z0-9_]{1,30}");
    private static final Set<String> RESERVED =
            Set.of("default", "public", "postgres", "template0", "template1");

    private PhysicalNames() {}

    public static String requireCode(String code) {
        if (code == null || !CODE.matcher(code).matches() || RESERVED.contains(code)) {
            throw new BizException(400, "租户编码不合法");
        }
        return code;
    }

    public static String schema(String code) {
        return requireSchema("t_" + requireCode(code));
    }

    public static String database(String code) {
        return requireDatabase("fb_" + requireCode(code));
    }

    public static String datasourceKey(String code) {
        return "ds_" + requireCode(code);
    }

    public static String requireSchema(String schema) {
        if (schema == null || !SCHEMA.matcher(schema).matches()) {
            throw new BizException(500, "租户 Schema 不合法");
        }
        return schema;
    }

    public static String requireDatabase(String database) {
        if (database == null || !DATABASE.matcher(database).matches()) {
            throw new BizException(500, "租户数据库名不合法");
        }
        return database;
    }
}
