package com.fastboot.cs.application;

import com.fastboot.starter.agent.AgentSession;
import org.springframework.stereotype.Service;

/**
 * 客服回复实现。
 *
 * <p>把企业、会话和客户原文写进用户消息，按 {@link CustomerDraft} 向 Agent 要结构化结果。模型把 {@code handoff}
 * 设为 true，或正文为空时，对渠道返回转人工。正文为空时改用固定兜底话术，避免把空白发给客户。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@Service
public class CustomerReplyService implements CustomerService {

    /**
     * 系统提示。
     *
     * <p>要求用简短口语回复，只根据客户这一句话作答。没有把握、涉及价格承诺或退款金额时必须转人工，
     * 并且不能编造企业没有提供的规则。
     */
    static final String PROMPT =
            """
            你是中小企业的客服，用简短口语回复客户。
            只根据客户这句话回答。没有把握、涉及价格承诺或退款金额时，handoff 设为 true，reply 写一句转人工的话。
            不要编造企业没有提供的规则。
            """;

    /**
     * 下层 Agent 会话。客服通过它调用模型，不持有 AgentScope 类型。
     */
    private final AgentSession agent;

    /**
     * 注入 Agent 会话。
     *
     * @param agent 一次调用组装一个 Agent 的会话
     */
    public CustomerReplyService(AgentSession agent) {
        this.agent = agent;
    }

    /**
     * {@inheritDoc}
     *
     * <p>用户消息包含企业编码、会话标识和客户原文。回复去掉空白后若为空，正文改为“这个问题我确认后回复你。”，
     * 且 {@code handoff} 为 true。
     */
    @Override
    public CustomerReply answer(CustomerTurn turn) {
        String user =
                """
                企业：%s
                会话：%s
                客户说：%s
                """
                        .formatted(turn.tenantCode(), turn.conversationId(), turn.text());
        CustomerDraft draft = agent.complete(PROMPT, user, CustomerDraft.class);
        String reply = draft.reply() == null ? "" : draft.reply().trim();
        boolean handoff = draft.handoff() || reply.isEmpty();
        if (reply.isEmpty()) {
            reply = "这个问题我确认后回复你。";
        }
        return new CustomerReply(reply, handoff);
    }
}
