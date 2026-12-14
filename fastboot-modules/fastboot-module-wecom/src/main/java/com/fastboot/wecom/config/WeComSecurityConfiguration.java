package com.fastboot.wecom.config;

import com.fastboot.starter.web.AnonymousApi;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 企业微信入口的登录放行。
 *
 * <p>微信客服回调没有管理后台的登录态。这里只声明路径，安全模块收集 {@link AnonymousApi} 后放行，企业微信模块不修改
 * Sa-Token 的拦截器。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@Configuration
public class WeComSecurityConfiguration {

    /**
     * 放行微信客服下的全部接口。
     *
     * <p>当前包含 {@code POST /api/wecom/kf/messages}。使用 {@code /api/wecom/kf/**}，后续同一入口下的回调可沿用。
     *
     * @return 匿名路径声明
     */
    @Bean
    public AnonymousApi wecomKfAnonymousApi() {
        return () -> List.of("/api/wecom/kf/**");
    }
}
