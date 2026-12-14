package com.fastboot.system.interfaces.dto;

import com.fastboot.starter.tenant.IsolationMode;

public record TenantResponse(
        long id,
        String code,
        String name,
        IsolationMode mode,
        String schemaName,
        String datasourceKey) {}
