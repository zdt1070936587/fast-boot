package com.fastboot.wecom.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fastboot.cs.application.CustomerReply;
import com.fastboot.cs.application.CustomerService;
import org.junit.jupiter.api.Test;

/**
 * 用假的客服验证企业微信如何组会话。
 *
 * <p>确认会话号为客服账号加外部联系人，并且转人工标记会原样返回。测试不启动 Spring，也不引用 AgentScope。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
class WeComSmartReplyServiceTest {

    @Test
    void passesWeComIdentityToCustomerService() {
        CustomerService customerService =
                turn -> {
                    assertEquals("acme", turn.tenantCode());
                    assertEquals("kf001:wm001", turn.conversationId());
                    assertEquals("在吗", turn.text());
                    return new CustomerReply("在的，请问什么事", false, "PRESALE");
                };

        WeComOutbound outbound =
                new WeComSmartReplyService(customerService)
                        .reply(new WeComInbound("acme", "kf001", "wm001", "在吗"));

        assertEquals("在的，请问什么事", outbound.text());
        assertEquals(false, outbound.handoff());
        assertEquals("PRESALE", outbound.scene());
    }

    @Test
    void keepsHandoffFromCustomerService() {
        CustomerService customerService = turn -> new CustomerReply("我确认后回复你", true, "AFTERSALE");

        WeComOutbound outbound =
                new WeComSmartReplyService(customerService)
                        .reply(new WeComInbound("acme", "kf001", "wm001", "退全款"));

        assertTrue(outbound.handoff());
    }
}
