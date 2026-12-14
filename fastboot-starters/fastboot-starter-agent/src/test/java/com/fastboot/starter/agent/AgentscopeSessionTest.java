package com.fastboot.starter.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fastboot.common.error.BizException;
import org.junit.jupiter.api.Test;

/**
 * 校验未配置模型时的失败行为。
 *
 * <p>模型标识为空白时返回 503，并且不会向 DashScope 发起网络调用。
 *
 * @author zhaodt
 * @date 2026-12-14
 */
class AgentscopeSessionTest {

    @Test
    void rejectsBlankModel() {
        AgentProperties properties = new AgentProperties();
        properties.setModel(" ");
        AgentscopeSession session = new AgentscopeSession(properties);

        BizException ex = assertThrows(BizException.class, () -> session.complete("系统", "你好"));

        assertEquals(503, ex.status());
    }
}
