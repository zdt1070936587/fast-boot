package com.fastboot.starter.tenant;

/** 一次请求要落到哪里。由控制面查出，再放进 {@link TenantContext}。 */
public record TenantRoute(
        long tenantId, String code, IsolationMode mode, String schemaName, String datasourceKey) {}
