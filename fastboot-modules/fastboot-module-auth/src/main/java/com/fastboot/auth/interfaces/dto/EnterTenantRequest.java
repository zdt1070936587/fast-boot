package com.fastboot.auth.interfaces.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 在多家租户里选定要进入的一家。
 *
 * @param chooseToken 登录后下发的选择凭证，短时有效
 * @param tenantCode 要进入的租户编码
 * @author zhaodt
 * @date 2026-12-15
 */
public record EnterTenantRequest(@NotBlank String chooseToken, @NotBlank String tenantCode) {}
