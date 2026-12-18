package com.fastboot.cs.interfaces.dto;

/**
 * 根据当前资料生成的回复。
 *
 * @param text 回复正文
 * @param handoff 为 true 时交给人工
 * @param scene PRESALE、AFTERSALE，或空字符串
 * @author zhaodt
 * @date 2026-12-18
 */
public record AskResponse(String text, boolean handoff, String scene) {}
