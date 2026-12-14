package com.fastboot.starter.agent;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Agent 自动配置。
 *
 * <p>在容器里还没有 {@link AgentSession} 时，注册基于 AgentScope 的默认实现，并启用 {@link AgentProperties}。
 * 测试或上层可以自行声明同类型的 Bean 来替换它。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@AutoConfiguration
@EnableConfigurationProperties(AgentProperties.class)
public class AgentAutoConfiguration {

    /**
     * 注册默认会话。
     *
     * @param properties 模型标识与密钥
     * @return 每次调用都新建 Agent 的会话
     */
    @Bean
    @ConditionalOnMissingBean(AgentSession.class)
    public AgentSession agentSession(AgentProperties properties) {
        return new AgentscopeSession(properties);
    }
}
