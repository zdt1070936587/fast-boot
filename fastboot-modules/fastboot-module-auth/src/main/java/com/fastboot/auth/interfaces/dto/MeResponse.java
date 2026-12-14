package com.fastboot.auth.interfaces.dto;

public record MeResponse(
        long userId,
        String username,
        String nickname,
        boolean platformAdmin,
        long tenantId,
        String tenantCode,
        String isolationMode,
        String schemaName) {}
