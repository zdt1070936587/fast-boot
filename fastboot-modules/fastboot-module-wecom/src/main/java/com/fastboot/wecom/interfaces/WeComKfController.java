package com.fastboot.wecom.interfaces;

import com.fastboot.common.api.R;
import com.fastboot.wecom.application.WeComInbound;
import com.fastboot.wecom.application.WeComOutbound;
import com.fastboot.wecom.application.WeComSmartReplyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信客服消息入口。
 *
 * <p>映射 {@code /api/wecom/kf}。该路径由 {@link com.fastboot.wecom.config.WeComSecurityConfiguration} 声明为匿名，
 * 供企业微信回调或内部调试直接调用。控制器只做参数校验和对象转换，回复逻辑在应用服务里。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@RestController
@RequestMapping("/api/wecom/kf")
public class WeComKfController {

    /**
     * 智能回复服务，负责把微信客服身份转成客服会话。
     */
    private final WeComSmartReplyService replies;

    /**
     * 注入智能回复服务。
     *
     * @param replies 企业微信智能回复
     */
    public WeComKfController(WeComSmartReplyService replies) {
        this.replies = replies;
    }

    /**
     * 接收一条已解密的客户消息，返回回复草稿。
     *
     * <p>校验失败时由全局异常处理返回 400。成功时 HTTP 与业务码均为成功，data 中带正文和是否转人工。
     *
     * @param request 企业、客服账号、外部联系人和客户原文
     * @return 统一响应，data 为回复草稿
     */
    @PostMapping("/messages")
    public R<WeComMessageResponse> receive(@Valid @RequestBody WeComMessageRequest request) {
        WeComOutbound outbound =
                replies.reply(
                        new WeComInbound(
                                request.tenantCode(), request.openKfId(), request.externalUserId(), request.text()));
        return R.ok(new WeComMessageResponse(outbound.text(), outbound.handoff(), outbound.scene()));
    }
}
