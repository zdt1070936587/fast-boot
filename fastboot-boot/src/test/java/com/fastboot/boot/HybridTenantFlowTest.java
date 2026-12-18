package com.fastboot.boot;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

        create(platformToken, "basic", "COLUMN", "admin", "secret12", null, null);
        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"account\":\"admin\",\"password\":\"secret12\"}"))
                .andExpect(status().isUnauthorized());
        String basicToken = login("basic", "admin", "admin123");
        assertMe(basicToken, "basic", "COLUMN", "public", false, "basic");
        mockMvc.perform(
                        post("/api/platform/tenants")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", "Bearer " + basicToken)
                                .header("X-Tenant-Code", "basic")
                                .content(tenantJson("nope", "COLUMN", "admin", "secret12", null, null)))
                .andExpect(status().isForbidden());

        create(platformToken, "acme", "SCHEMA", "admin", "secret12", null, null);
        String acmeToken = login("acme", "admin", "admin123");
        assertMe(acmeToken, "acme", "SCHEMA", "t_acme", false, "acme");

        create(platformToken, "vip", "DATABASE", "admin", "secret12", null, null);
        String vipToken = login("vip", "admin", "admin123");
        assertMe(vipToken, "vip", "DATABASE", "public", false, "vip");

        create(platformToken, "solo", "COLUMN", "solo", "secret12", "solo@example.com", "13800138000");
        String emailToken = login("solo", "solo@example.com", "secret12");
        assertMe(emailToken, "solo", "COLUMN", "public", false, "solo");
        String phoneToken = login("solo", "13800138000", "secret12");
        assertMe(phoneToken, "solo", "COLUMN", "public", false, "solo");

        mockMvc.perform(
                        get("/api/platform/tenants")
                                .header("Authorization", "Bearer " + platformToken)
                                .header("X-Tenant-Code", "default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'basic')].name", hasItem("basic")));
        mockMvc.perform(
                        put("/api/platform/tenants/basic")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", "Bearer " + platformToken)
                                .header("X-Tenant-Code", "default")
                                .content("{\"name\":\"基础客户\",\"status\":\"ENABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("基础客户"));
        mockMvc.perform(
                        post("/api/auth/logout")
                                .header("Authorization", "Bearer " + basicToken)
                                .header("X-Tenant-Code", "basic"))
                .andExpect(status().isOk());
        mockMvc.perform(
                        get("/api/auth/me")
                                .header("Authorization", "Bearer " + basicToken)
                                .header("X-Tenant-Code", "basic"))
                .andExpect(status().isUnauthorized());

        MvcResult choices =
                mockMvc.perform(
                                post("/api/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\"account\":\"admin\",\"password\":\"admin123\"}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.entered").value(false))
                        .andExpect(jsonPath("$.data.tenants[?(@.code == 'acme')].name", hasItem("acme")))
                        .andReturn();
        String chooseToken =
                JsonPath.read(choices.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.chooseToken");
        mockMvc.perform(
                        post("/api/auth/enter")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"chooseToken":"%s","tenantCode":"missing"}
                                        """
                                                .formatted(chooseToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(
                        post("/api/auth/enter")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"chooseToken":"%s","tenantCode":"vip"}
                                        """
                                                .formatted(chooseToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.entered").value(true))
                .andExpect(jsonPath("$.data.tenantCode").value("vip"));

        long columnId = addReference(platformToken, "default", "PRESALE", "默认营业时间");
        mockMvc.perform(
                        get("/api/cs/references")
                                .header("Authorization", "Bearer " + acmeToken)
                                .header("X-Tenant-Code", "acme"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.title == '默认营业时间')]", empty()));
        mockMvc.perform(
                        delete("/api/cs/references/" + columnId)
                                .header("Authorization", "Bearer " + acmeToken)
                                .header("X-Tenant-Code", "acme"))
                .andExpect(status().isNotFound());
        deleteReference(platformToken, "default", columnId);

        long schemaId = addReference(acmeToken, "acme", "AFTERSALE", "归还说明");
        mockMvc.perform(
                        get("/api/cs/references")
                                .header("Authorization", "Bearer " + platformToken)
                                .header("X-Tenant-Code", "default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.title == '归还说明')]", empty()));
        deleteReference(acmeToken, "acme", schemaId);
    }

    private String login(String tenant, String account, String password) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"account":"%s","password":"%s"}
                                                """
                                                        .formatted(account, password)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(0))
                        .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        boolean entered = JsonPath.read(body, "$.data.entered");
        if (entered) {
            return JsonPath.read(body, "$.data.tokenValue");
        }
        String chooseToken = JsonPath.read(body, "$.data.chooseToken");
        MvcResult enteredResult =
                mockMvc.perform(
                                post("/api/auth/enter")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"chooseToken":"%s","tenantCode":"%s"}
                                                """
                                                        .formatted(chooseToken, tenant)))
                        .andExpect(status().isOk())
                        .andReturn();
        return JsonPath.read(
                enteredResult.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.tokenValue");
    }

    private void create(
            String token, String code, String mode, String username, String password, String email, String phone)
            throws Exception {
        mockMvc.perform(
                        post("/api/platform/tenants")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("Authorization", "Bearer " + token)
                                .header("X-Tenant-Code", "default")
                                .content(tenantJson(code, mode, username, password, email, phone)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mode").value(mode))
                .andExpect(jsonPath("$.data.code").value(code));
    }

    private long addReference(String token, String tenant, String scene, String title) throws Exception {
        MvcResult created =
                mockMvc.perform(
                                post("/api/cs/references")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .header("Authorization", "Bearer " + token)
                                        .header("X-Tenant-Code", tenant)
                                        .content(
                                                """
                                                {"scene":"%s","title":"%s","content":"按资料回复，不要另作承诺"}
                                                """
                                                        .formatted(scene, title)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.scene").value(scene))
                        .andReturn();
        Number id =
                JsonPath.read(created.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.id");
        mockMvc.perform(
                        get("/api/cs/references")
                                .header("Authorization", "Bearer " + token)
                                .header("X-Tenant-Code", tenant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.title == '" + title + "')].title", not(empty())));
        return id.longValue();
    }

    private void deleteReference(String token, String tenant, long id) throws Exception {
        mockMvc.perform(
                        delete("/api/cs/references/" + id)
                                .header("Authorization", "Bearer " + token)
                                .header("X-Tenant-Code", tenant))
                .andExpect(status().isOk());
        mockMvc.perform(
                        get("/api/cs/references")
                                .header("Authorization", "Bearer " + token)
                                .header("X-Tenant-Code", tenant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + id + ")]", empty()));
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

    private static String tenantJson(
            String code, String mode, String username, String password, String email, String phone) {
        String emailJson = email == null ? "null" : "\"" + email + "\"";
        String phoneJson = phone == null ? "null" : "\"" + phone + "\"";
        return """
                {"code":"%s","name":"%s","mode":"%s","adminUsername":"%s","adminPassword":"%s","adminEmail":%s,"adminPhone":%s}
                """
                .formatted(code, code, mode, username, password, emailJson, phoneJson);
    }
}
