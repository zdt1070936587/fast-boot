package com.fastboot.wecom.application;

/**
 * 已经解密的一条微信客服消息。
 *
 * <p>本类型位于企业微信应用层，给智能回复使用。接口层的请求体校验通过后，再转换成这个对象。解密和签名校验尚未在这里做。
 *
 * @param tenantCode 企业编码，对应本系统里的租户，随消息交给客服
 * @param openKfId 微信客服账号。与外部联系人一起组成会话号
 * @param externalUserId 外部联系人，个人微信用户进入客服会话后的标识
 * @param text 客户原文。当前只处理文本
 * @author zhaodt
 * @date 2026-12-14
 */
public record WeComInbound(String tenantCode, String openKfId, String externalUserId, String text) {}
