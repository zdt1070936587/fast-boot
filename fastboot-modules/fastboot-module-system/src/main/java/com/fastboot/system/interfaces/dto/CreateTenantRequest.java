package com.fastboot.system.interfaces.dto;

import com.fastboot.starter.tenant.IsolationMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTenantRequest(
        @NotBlank @Pattern(regexp = "[a-z][a-z0-9_]{1,30}", message = "需为小写字母、数字或下划线") String code,
        @NotBlank @Size(max = 128) String name,
        @NotNull IsolationMode mode,
        @NotBlank @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9_]{2,63}", message = "不合法") String adminUsername,
        @NotBlank @Size(min = 6, max = 64) String adminPassword,
        @Size(max = 128) String adminEmail,
        @Size(max = 20) String adminPhone) {}
