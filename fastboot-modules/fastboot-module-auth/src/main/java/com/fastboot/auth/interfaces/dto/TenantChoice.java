package com.fastboot.auth.interfaces.dto;

/**
 * 供用户选择的一家已绑定租户。
 *
 * @param code 租户编码
 * @param name 租户名称
 * @param mode 隔离方式
 * @author zhaodt
 * @date 2026-12-15
 */
public record TenantChoice(String code, String name, String mode) {}
