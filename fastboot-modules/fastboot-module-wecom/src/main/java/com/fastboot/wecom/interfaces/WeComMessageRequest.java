package com.fastboot.wecom.interfaces;

import jakarta.validation.constraints.NotBlank;

/**
 * 微信客服入站请求。
 *
 * <p>供 {@code POST /api/wecom/kf/messages} 使用。四个字段都不能为空白。调用方需要先完成企业微信的签名校验和解密，
 * 本接口接收的是明文。
 *
 * @param tenantCode 企业编码，对应本系统租户
 * @param openKfId 微信客服账号
 * @param externalUserId 外部联系人
 * @param text 客户原文
 * @author zhaodt
 * @date 2026-12-14
 */
public record WeComMessageRequest(
        @NotBlank String tenantCode,
        @NotBlank String openKfId,
        @NotBlank String externalUserId,
        @NotBlank String text) {}
