package com.fastboot.starter.agent;

import com.fastboot.common.error.BizException;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.UserMessage;
import io.agentscope.extensions.model.dashscope.DashScopeChatModel;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * 基于 AgentScope 的一次性会话。
 *
 * <p>每次 {@code complete} 都新建一个名为 {@code fastboot} 的 ReActAgent，不复用官方 starter 里的单例记忆。
 * 模型标识为空时返回 503。配置了密钥时使用非流式 DashScope 模型；未配置密钥时把模型标识交给 AgentScope 注册表。
 * 单次调用最多等待 {@link #TIMEOUT}。运行时失败记错误日志并转成 502，避免把供应商异常直接抛给渠道。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
final class AgentscopeSession implements AgentSession {

    private static final Logger log = LoggerFactory.getLogger(AgentscopeSession.class);

    /**
     * 单次模型调用的最长等待时间。
     *
     * <p>到时未返回则中断本次调用，并由外层转成 502。客服场景不在这里做重试。
     */
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    /**
     * 模型标识与密钥，来自 {@code fastboot.agent}。
     */
    private final AgentProperties properties;

    /**
     * 使用当前进程的模型配置创建会话。
     *
     * @param properties 模型标识与密钥
     */
    AgentscopeSession(AgentProperties properties) {
        this.properties = properties;
    }

    /**
     * {@inheritDoc}
     *
     * <p>文本为空或只有空白时抛出 502，提示“模型没有返回文本”。
     */
    @Override
    public String complete(String systemPrompt, String userMessage) {
        Msg result = call(systemPrompt, userMessage, null);
        String text = result.getTextContent();
        if (text == null || text.isBlank()) {
            throw new BizException(502, "模型没有返回文本");
        }
        return text.trim();
    }

    /**
     * {@inheritDoc}
     *
     * <p>结构化对象为空时抛出 502，提示“模型没有返回结构化结果”。
     */
    @Override
    public <T> T complete(String systemPrompt, String userMessage, Class<T> schema) {
        Msg result = call(systemPrompt, userMessage, schema);
        T structured = result.getStructuredData(schema);
        if (structured == null) {
            throw new BizException(502, "模型没有返回结构化结果");
        }
        return structured;
    }

    /**
     * 执行一次模型调用。
     *
     * <p>{@code schema} 为空时只要文本；有值时按该类型要结构化输出。阻塞等待结束后结果为空则抛出 502。
     *
     * @param systemPrompt 系统提示
     * @param userMessage 用户原文
     * @param schema 结构化结果类型，纯文本调用时为 {@code null}
     * @return 模型消息
     */
    private Msg call(String systemPrompt, String userMessage, Class<?> schema) {
        String model = properties.getModel();
        if (model == null || model.isBlank()) {
            throw new BizException(503, "未配置模型");
        }
        ReActAgent agent = newAgent(systemPrompt, model);
        try {
            Mono<Msg> mono =
                    schema == null
                            ? agent.call(List.of(new UserMessage("user", userMessage)))
                            : agent.call(List.of(new UserMessage("user", userMessage)), schema);
            Msg result = mono.block(TIMEOUT);
            if (result == null) {
                throw new BizException(502, "模型没有返回");
            }
            return result;
        } catch (BizException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("模型调用失败", ex);
            throw new BizException(502, "模型调用失败");
        }
    }

    /**
     * 按当前密钥组装一个新的 ReActAgent。
     *
     * <p>密钥为空时使用完整模型标识。密钥有值时截取冒号后的模型名，并关闭流式输出。
     *
     * @param systemPrompt 系统提示
     * @param model 模型标识
     * @return 尚未调用的 Agent
     */
    private ReActAgent newAgent(String systemPrompt, String model) {
        var builder = ReActAgent.builder().name("fastboot").sysPrompt(systemPrompt);
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            return builder.model(model).build();
        }
        int split = model.indexOf(':');
        String modelName = split < 0 ? model : model.substring(split + 1);
        return builder
                .model(DashScopeChatModel.builder().apiKey(apiKey).modelName(modelName).stream(false).build())
                .build();
    }
}
