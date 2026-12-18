package com.fastboot.cs.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 新增一条售前或售后资料。
 *
 * @param scene PRESALE 或 AFTERSALE
 * @param title 标题
 * @param content 回复时可以引用的正文
 * @author zhaodt
 * @date 2026-12-18
 */
public record SaveReferenceRequest(
        @NotBlank @Pattern(regexp = "PRESALE|AFTERSALE", message = "只能是售前或售后") String scene,
        @NotBlank @Size(max = 80) String title,
        @NotBlank @Size(max = 2000) String content) {}
