package com.fastboot.system.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改租户名称和启停状态。
 *
 * @param name 显示名称，最长 128 个字符
 * @param status ENABLED 或 DISABLED
 * @author zhaodt
 * @date 2026-12-15
 */
public record UpdateTenantRequest(@NotBlank @Size(max = 128) String name, @NotBlank String status) {}
