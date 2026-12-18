package com.fastboot.cs.application;

/**
 * 客服给出的回复。
 *
 * <p>渠道拿到后决定展示草稿还是继续转人工。{@code handoff} 为 true 时，{@code text} 仍是可以先发给客户的过渡语，
 * 例如“这个问题我确认后回复你。”
 *
 * @param text 回复正文，已去掉首尾空白；模型没写出正文时由客服填入兜底话术
 * @param handoff 为 true 时转人工。模型主动要求转人工，或正文为空时都会是 true
 * @param scene 这轮判定的场景，PRESALE 为售前，AFTERSALE 为售后；无法判断时为空
 * @author zhaodt
 * @date 2026-12-14
 */
public record CustomerReply(String text, boolean handoff, String scene) {}
