package com.fastboot.starter.agent;

/**
 * Agent 会话契约。
 *
 * <p>每次调用由实现方组装一个新的 Agent，结束后即丢弃，这里不保存多轮记忆。客服等上层只依赖本接口，
 * 通过系统提示和用户原文驱动模型。需要固定字段时传入结果类型，由实现方解析成该类型的对象。模型未配置、
 * 调用失败或结果为空时抛出业务异常。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
public interface AgentSession {

    /**
     * 按系统提示回答一句，返回模型给出的纯文本。
     *
     * <p>文本会去掉首尾空白。模型没有返回文本时抛出业务异常，调用方据此决定是否转人工。
     *
     * @param systemPrompt 系统提示，约束角色、口径和不能编造的内容
     * @param userMessage 用户原文，由上层拼好企业、会话等上下文
     * @return 去掉首尾空白后的回复文本
     */
    String complete(String systemPrompt, String userMessage);

    /**
     * 按给定类型解析结构化结果。
     *
     * <p>结果类型的字段名会交给模型作为输出结构。解析结果为空时抛出业务异常。上层用自己的类型接收，
     * 本接口不绑定客服或企业微信的数据结构。
     *
     * @param systemPrompt 系统提示，约束角色、口径和不能编造的内容
     * @param userMessage 用户原文，由上层拼好企业、会话等上下文
     * @param schema 期望的结果类型，须能被模型按字段填充
     * @param <T> 结果类型
     * @return 按 {@code schema} 解析出的对象
     */
    <T> T complete(String systemPrompt, String userMessage, Class<T> schema);
}
