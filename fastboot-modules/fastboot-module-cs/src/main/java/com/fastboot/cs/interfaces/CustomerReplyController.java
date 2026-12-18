package com.fastboot.cs.interfaces;

import com.fastboot.common.api.R;
import com.fastboot.common.error.BizException;
import com.fastboot.cs.application.CustomerReply;
import com.fastboot.cs.application.CustomerService;
import com.fastboot.cs.application.CustomerTurn;
import com.fastboot.cs.interfaces.dto.AskRequest;
import com.fastboot.cs.interfaces.dto.AskResponse;
import com.fastboot.starter.tenant.TenantContext;
import com.fastboot.starter.tenant.TenantRoute;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用当前租户的资料，对一句已经拿到的客户消息生成回复。
 *
 * <p>这个入口给企业端试回复。企业微信仍走自己的消息入口，两边调用同一个客服端口。
 *
 * @author zhaodt
 * @date 2026-12-18
 */
@RestController
@RequestMapping("/api/cs/replies")
public class CustomerReplyController {

    private final CustomerService customerService;

    /**
     * @param customerService 客服回复
     */
    public CustomerReplyController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * 生成一轮回复。
     *
     * @param request 客户原文
     * @return 正文、是否转人工，以及售前或售后
     */
    @PostMapping
    public R<AskResponse> ask(@Valid @RequestBody AskRequest request) {
        TenantRoute route = TenantContext.route();
        if (route == null) {
            throw new BizException(400, "缺少租户上下文");
        }
        CustomerReply reply = customerService.answer(new CustomerTurn(route.code(), "desk", request.text()));
        return R.ok(new AskResponse(reply.text(), reply.handoff(), reply.scene()));
    }
}
