package com.fastboot.starter.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Agent 模型配置，绑定前缀 {@code fastboot.agent}。
 *
 * <p>密钥可以写在 {@code api-key}，也可以由环境变量 {@code DASHSCOPE_API_KEY} 注入到该项。密钥为空时进程仍能启动，
 * 真正调用模型时才失败，方便本地先把接口跑起来。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
@ConfigurationProperties(prefix = "fastboot.agent")
public class AgentProperties {

    /**
     * 模型标识，默认 {@code dashscope:qwen-plus}。
     *
     * <p>冒号前是供应商，冒号后是模型名。配置了密钥时只把冒号后的名字传给 DashScope；未配置密钥时把整段标识交给
     * AgentScope 的模型注册表。空白值会在调用时被拒绝。
     */
    private String model = "dashscope:qwen-plus";

    /**
     * DashScope 调用密钥。
     *
     * <p>空字符串表示尚未配置。有值时按该密钥构造非流式的 DashScope 模型；无值时沿用模型标识，由注册表解析。
     */
    private String apiKey = "";

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
}
