package com.fastboot.cs.application;

/**
 * 客户的一轮发言。
 *
 * <p>客服只认识企业、会话和原文，不解析会话号属于哪个渠道。企业微信会把客服账号和外部联系人拼成会话号后再传入。
 * 当前实现按单轮处理，会话号写进提示词，供模型区分是哪一段对话。
 *
 * @param tenantCode 企业编码，把这轮对话归到对应租户。客服不据此查询租户表
 * @param conversationId 会话标识，由渠道生成。客服只把它写入提示词
 * @param text 客户本轮原文
 * @author zhaodt
 * @date 2026-12-14
 */
public record CustomerTurn(String tenantCode, String conversationId, String text) {}
