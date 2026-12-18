package com.fastboot.cs.interfaces.dto;

import java.time.Instant;

/**
 * 返回给维护页面的一条参考资料。
 *
 * @param id 主键，删除时使用
 * @param scene PRESALE 或 AFTERSALE
 * @param title 标题
 * @param content 正文
 * @param createdAt 写入时间
 * @author zhaodt
 * @date 2026-12-18
 */
public record ReferenceResponse(Long id, String scene, String title, String content, Instant createdAt) {}
