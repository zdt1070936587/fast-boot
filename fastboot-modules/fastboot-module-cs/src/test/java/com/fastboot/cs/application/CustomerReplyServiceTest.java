package com.fastboot.cs.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fastboot.starter.agent.AgentSession;
import com.fastboot.starter.tenant.IsolationMode;
import com.fastboot.starter.tenant.TenantRoute;
import com.fastboot.starter.tenant.TenantRouteLookup;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 用假的 Agent 会话验证客服如何使用资料并处理草稿。
 *
 * <p>覆盖资料进入提示词、正常正文，以及正文为空白时改成转人工兜底话术。测试不调用真实模型。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
class CustomerReplyServiceTest {

    @Test
    void mapsStructuredDraftAndIncludesReference() {
        AgentSession agent =
                new AgentSession() {
                    @Override
                    public String complete(String systemPrompt, String userMessage) {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public <T> T complete(String systemPrompt, String userMessage, Class<T> schema) {
                        assertTrue(systemPrompt.contains("客服"));
                        assertTrue(userMessage.contains("营业时间"));
                        assertTrue(userMessage.contains("上午九点到晚上六点"));
                        assertTrue(userMessage.contains("什么时候营业"));
                        return schema.cast(new CustomerDraft("上午九点到晚上六点", false, "PRESALE"));
                    }
                };
        ReferenceCatalog catalog =
                () -> List.of(new ReferencePiece("PRESALE", "营业时间", "上午九点到晚上六点"));

        CustomerReply reply =
                service(agent, catalog).answer(new CustomerTurn("acme", "kf:user", "什么时候营业"));

        assertEquals("上午九点到晚上六点", reply.text());
        assertEquals(false, reply.handoff());
        assertEquals("PRESALE", reply.scene());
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
                        assertTrue(userMessage.contains("（暂无）"));
                        return schema.cast(new CustomerDraft("  ", false, "售后"));
                    }
                };

        CustomerReply reply =
                service(agent, List::of).answer(new CustomerTurn("acme", "kf:user", "退款"));

        assertTrue(reply.handoff());
        assertEquals("这个问题我确认后回复你。", reply.text());
        assertEquals("AFTERSALE", reply.scene());
    }

    private static CustomerReplyService service(AgentSession agent, ReferenceCatalog catalog) {
        TenantRouteLookup lookup =
                new TenantRouteLookup() {
                    @Override
                    public TenantRoute requireByCode(String code) {
                        return new TenantRoute(1, code, IsolationMode.COLUMN, "public", null);
                    }

                    @Override
                    public void evict(String code) {}
                };
        return new CustomerReplyService(agent, catalog, lookup);
    }
}
