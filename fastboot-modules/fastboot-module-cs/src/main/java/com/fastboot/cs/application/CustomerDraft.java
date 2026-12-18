package com.fastboot.cs.application;

/**
 * 模型返回的客服草稿。
 *
 * <p>字段名会进入结构化输出，改名会影响模型填空。客服在收到草稿后再做空回复兜底，渠道不直接使用这个类型。
 *
 * @param reply 拟回复的正文。模型不确定时写一句转人工的话，也可能留空
 * @param handoff 模型对这轮没有把握时为 true，包括资料里没有的价格、库存、赔付和订单状态
 * @param scene 售前填 PRESALE，售后填 AFTERSALE
 * @author zhaodt
 * @date 2026-12-14
 */
public record CustomerDraft(String reply, boolean handoff, String scene) {}
