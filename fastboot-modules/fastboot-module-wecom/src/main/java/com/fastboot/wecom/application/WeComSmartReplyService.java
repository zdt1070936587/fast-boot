package com.fastboot.wecom.application;

import com.fastboot.cs.application.CustomerReply;
import com.fastboot.cs.application.CustomerService;
import com.fastboot.cs.application.CustomerTurn;
import org.springframework.stereotype.Service;

/**
 * 企业微信智能回复。
 *
 * <p>把微信客服的一条入站消息转成客服的一轮发言。会话号由客服账号和外部联系人用冒号拼接，客服不需要知道这两个字段的渠道含义。
 * 本服务只依赖 {@link CustomerService}，不引用 AgentScope。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@Service
public class WeComSmartReplyService {

    /**
     * 客服回复端口。企业微信通过它取得正文和是否转人工。
     */
    private final CustomerService customerService;

    /**
     * 注入客服端口。
     *
     * @param customerService 客服回复实现
     */
    public WeComSmartReplyService(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * 为一条微信客服消息生成回复。
     *
     * <p>会话标识格式为 {@code openKfId:externalUserId}。客服返回的正文和转人工标记原样交给渠道。
     *
     * @param inbound 已经解密的入站消息
     * @return 回复正文和是否转人工
     */
    public WeComOutbound reply(WeComInbound inbound) {
        CustomerReply answer =
                customerService.answer(
                        new CustomerTurn(
                                inbound.tenantCode(),
                                inbound.openKfId() + ":" + inbound.externalUserId(),
                                inbound.text()));
        return new WeComOutbound(answer.text(), answer.handoff(), answer.scene());
    }
}
