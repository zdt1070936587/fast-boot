package com.fastboot.auth.interfaces.dto;

import java.util.List;

/**
 * 登录结果。只绑定一家租户时直接进入；绑定多家时返回选择列表，还不签发进入租户的令牌。
 *
 * @param entered 为 true 时已经进入一家租户
 * @param tokenName 令牌头名称，尚未进入租户时为空
 * @param tokenValue 令牌，尚未进入租户时为空
 * @param tenantId 进入的租户主键
 * @param tenantCode 进入的租户编码
 * @param isolationMode 隔离方式
 * @param platformAdmin 是否平台管理员
 * @param chooseToken 多家租户时的选择凭证
 * @param tenants 可进入的租户
 * @author zhaodt
 * @date 2026-12-15
 */
public record LoginResponse(
        boolean entered,
        String tokenName,
        String tokenValue,
        Long tenantId,
        String tenantCode,
        String isolationMode,
        Boolean platformAdmin,
        String chooseToken,
        List<TenantChoice> tenants) {}
