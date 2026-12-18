package com.fastboot.system.interfaces.dto;

import java.time.Instant;

/**
 * 控制面上的一条租户档案。隔离方式在开通时确定，配置只能改名称和状态。
 *
 * @param id 租户主键
 * @param code 租户编码
 * @param name 显示名称
 * @param mode 隔离方式，COLUMN、SCHEMA 或 DATABASE
 * @param schemaName 业务表所在 Schema
 * @param datasourceKey 超级 VIP 的数据源键，其余为空
 * @param status ENABLED 表示可登录，DISABLED 表示停用
 * @param createdAt 开通时间
 * @author zhaodt
 * @date 2026-12-15
 */
public record TenantProfile(
        long id,
        String code,
        String name,
        String mode,
        String schemaName,
        String datasourceKey,
        String status,
        Instant createdAt) {}
