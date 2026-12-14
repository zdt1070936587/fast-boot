package com.fastboot.auth.interfaces.dto;

public record LoginResponse(
        String tokenName, String tokenValue, long tenantId, String tenantCode, String isolationMode) {}
