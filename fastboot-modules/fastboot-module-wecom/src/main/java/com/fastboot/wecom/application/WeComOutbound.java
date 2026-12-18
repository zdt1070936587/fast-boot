package com.fastboot.wecom.application;

/**
 * 准备回给客户的内容。
 *
 * <p>这是智能回复的结果，还没有调用企业微信发消息接口。调用方可以先展示草稿，或在 {@code handoff} 为 true 时转给人工坐席。
 *
 * @param text 回复正文，来自客服，空回复时已换成兜底话术
 * @param handoff 为 true 时转人工，正文仍可作为过渡语
 * @param scene PRESALE 为售前，AFTERSALE 为售后，无法判断时为空
 * @author zhaodt
 * @date 2026-12-14
 */
public record WeComOutbound(String text, boolean handoff, String scene) {}
