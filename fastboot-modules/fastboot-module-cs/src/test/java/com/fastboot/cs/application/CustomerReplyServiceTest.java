package com.fastboot.cs.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fastboot.starter.agent.AgentSession;
import org.junit.jupiter.api.Test;

/**
 * 用假的 Agent 会话验证客服如何处理草稿。
 *
 * <p>覆盖正常正文，以及正文为空白时改成转人工兜底话术。测试不调用真实模型。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
class CustomerReplyServiceTest {

    @Test
    void mapsStructuredDraft() {
        AgentSession agent =
                new AgentSession() {
                    @Override
                    public String complete(String systemPrompt, String userMessage) {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public <T> T complete(String systemPrompt, String userMessage, Class<T> schema) {
                        assertTrue(systemPrompt.contains("客服"));
                        assertTrue(userMessage.contains("什么时候营业"));
                        return schema.cast(new CustomerDraft("上午九点到晚上六点", false));
                    }
                };
        CustomerReplyService service = new CustomerReplyService(agent);

        CustomerReply reply =
                service.answer(new CustomerTurn("acme", "kf:user", "什么时候营业"));

        assertEquals("上午九点到晚上六点", reply.text());
        assertEquals(false, reply.handoff());
    }

    @Test
    void emptyReplyBecomesHandoff() {
        AgentSession agent =
                new AgentSession() {
                    @Override
                    public String complete(String systemPrompt, String userMessage) {
                        return "";
                    }

                    @Override
                    public <T> T complete(String systemPrompt, String userMessage, Class<T> schema) {
                        return schema.cast(new CustomerDraft("  ", false));
                    }
                };

        CustomerReply reply = new CustomerReplyService(agent).answer(new CustomerTurn("acme", "kf:user", "退款"));

        assertTrue(reply.handoff());
        assertEquals("这个问题我确认后回复你。", reply.text());
    }
}
