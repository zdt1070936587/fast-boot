package com.fastboot.wecom.interfaces;

/**
 * 微信客服回复草稿。
 *
 * <p>放在统一响应 {@code R} 的 data 里。{@code handoff} 告诉调用方这轮要不要转人工，{@code text} 是可以先展示的正文。
 * 本响应不会触发企业微信的发消息接口。
 *
 * @param text 回复正文
 * @param handoff 为 true 时转人工
 * @param scene PRESALE 为售前，AFTERSALE 为售后，无法判断时为空
 * @author zhaodt
 * @date 2026-12-14
 */
public record WeComMessageResponse(String text, boolean handoff, String scene) {}
