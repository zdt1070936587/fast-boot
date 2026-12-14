package com.fastboot.starter.tenant;

/** 租户物理隔离级别。等级记在租户上，不记在每个登录用户上。 */
public enum IsolationMode {
    /** 普通租户：基础库 public，用 tenant_id 区分。 */
    COLUMN,
    /** VIP：基础库中的独立 Schema。 */
    SCHEMA,
    /** 超级 VIP：独立数据库。 */
    DATABASE
}
