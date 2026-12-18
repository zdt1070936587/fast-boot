package com.fastboot.auth.interfaces.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求。账号、邮箱和手机号都可以填在 account 里。
 *
 * @param account 邮箱、手机号或账号
 * @param password 密码
 * @author zhaodt
 * @date 2026-12-15
 */
public record LoginRequest(@NotBlank String account, @NotBlank String password) {}
