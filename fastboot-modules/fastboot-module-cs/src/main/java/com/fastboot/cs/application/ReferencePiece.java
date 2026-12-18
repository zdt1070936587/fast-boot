package com.fastboot.cs.application;

/**
 * 放进回复提示词的一条参考资料。
 *
 * <p>只保留场景、标题和正文。主键和创建时间留给维护接口，不送给模型。
 *
 * @param scene PRESALE 表示售前，AFTERSALE 表示售后
 * @param title 资料标题，方便人认出这条在讲什么
 * @param content 可以引用的说法。模型不能超出这段文字另作承诺
 * @author zhaodt
 * @date 2026-12-18
 */
public record ReferencePiece(String scene, String title, String content) {}
