package com.fastboot.cs.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 用一句已经拿到的客户消息生成回复。
 *
 * @param text 客户原文
 * @author zhaodt
 * @date 2026-12-18
 */
public record AskRequest(@NotBlank @Size(max = 1000) String text) {}
