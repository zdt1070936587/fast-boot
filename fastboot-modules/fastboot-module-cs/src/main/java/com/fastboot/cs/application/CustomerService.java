package com.fastboot.cs.application;

/**
 * 客服回复端口。
 *
 * <p>企业微信等渠道只依赖本接口提交一轮发言。客服内部再调用 Agent 会话，渠道不能直接引用 AgentScope。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
public interface CustomerService {

    /**
     * 回答一轮客户发言。
     *
     * <p>实现方负责系统提示、结构化草稿和空回复兜底。返回值里的正文可以直接给渠道展示。
     *
     * @param turn 客户这一轮的企业、会话和原文
     * @return 回复正文，以及是否转人工
     */
    CustomerReply answer(CustomerTurn turn);
}
