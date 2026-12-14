package com.fastboot.boot;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class HybridTenantFlowTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void opensThreeIsolationModes() throws Exception {
        String platformToken = login("default", "admin", "admin123");
        assertMe(platformToken, "default", "COLUMN", "public", true, "平台管理员");

        create(platformToken, "basic", "COLUMN");
        String basicToken = login("basic", "admin", "secret12");
        assertMe(basicToken, "basic", "COLUMN", "public", false, "basic");
        mockMvc.perform(
                        post("/api/platform/tenants")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", "Bearer " + basicToken)
                                .header("X-Tenant-Code", "basic")
                                .content(tenantJson("nope", "COLUMN")))
                .andExpect(status().isForbidden());

        create(platformToken, "acme", "SCHEMA");
        String acmeToken = login("acme", "admin", "secret12");
        assertMe(acmeToken, "acme", "SCHEMA", "t_acme", false, "acme");

        create(platformToken, "vip", "DATABASE");
        String vipToken = login("vip", "admin", "secret12");
        assertMe(vipToken, "vip", "DATABASE", "public", false, "vip");

        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("X-Tenant-Code", "default")
                                .content(
                                        """
                                        {"tenantCode":"acme","username":"admin","password":"secret12"}
                                        """))
                .andExpect(status().isBadRequest());
    }

    private String login(String tenant, String username, String password) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .header("X-Tenant-Code", tenant)
                                        .content(
                                                """
                                                {"tenantCode":"%s","username":"%s","password":"%s"}
                                                """
                                                        .formatted(tenant, username, password)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(0))
                        .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.tokenValue");
    }

    private void create(String token, String code, String mode) throws Exception {
        mockMvc.perform(
                        post("/api/platform/tenants")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", "Bearer " + token)
                                .header("X-Tenant-Code", "default")
                                .content(tenantJson(code, mode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value(mode))
                .andExpect(jsonPath("$.data.code").value(code));
    }

    private void assertMe(
            String token, String tenant, String mode, String schema, boolean platformAdmin, String nickname)
            throws Exception {
        mockMvc.perform(
                        get("/api/auth/me")
                                .header("Authorization", "Bearer " + token)
                                .header("X-Tenant-Code", tenant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tenantCode").value(tenant))
                .andExpect(jsonPath("$.data.isolationMode").value(mode))
                .andExpect(jsonPath("$.data.schemaName").value(schema))
                .andExpect(jsonPath("$.data.platformAdmin").value(platformAdmin))
                .andExpect(jsonPath("$.data.nickname").value(nickname));
    }

    private static String tenantJson(String code, String mode) {
        return """
                {"code":"%s","name":"%s","mode":"%s","adminUsername":"admin","adminPassword":"secret12"}
                """
                .formatted(code, code, mode);
    }
}
