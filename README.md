# fast-boot

Spring Boot 4 混合多租户脚手架。默认一个单体进程，业务模块只依赖租户上下文，不关心连接落在哪。

| 组件 | 版本 |
| --- | --- |
| JDK | 25 |
| Spring Boot | 4.2.0 |
| MyBatis-Plus | 3.5.19 |
| PostgreSQL | 16 |
| Sa-Token | 1.46.0 |
| Redisson | 4.9.0 |
| SLF4J | 2.0.20 |
| Logback | 1.6.6 |
| AgentScope | 2.0.5 |

当前机器如果 `java -version` 仍是 8，把 `JAVA_HOME` 指到 JDK 25 再编译。这台环境上的安装路径是 `D:\Program Files\jdk\OpenJDK25U\jdk-25.0.5+8`。

## 架构

```mermaid
flowchart TB
    Client[客户端] --> Boot[fastboot-boot]
    Boot --> Gate[TenantWebInterceptor]
    Gate --> Token[Sa-Token 会话存在 Redisson]
    Gate --> Route[TenantRouteLookup]
    Route --> Redis[(路由缓存)]
    Route --> Control[(控制面 public)]

    Gate --> Ctx[TenantContext]
    Ctx --> Mode{isolation_mode}
    Mode -->|COLUMN 普通| Line[追加 tenant_id]
    Mode -->|SCHEMA VIP| Path[search_path 指向 t_编码]
    Mode -->|DATABASE 超级VIP| Pool[独立连接池]

    Line --> Public[(基础库 public)]
    Path --> Schema[(基础库 t_编码)]
    Pool --> Dedicated[(独立数据库)]
```

控制面永远在基础库 `public`：`sys_tenant`、`sys_tenant_datasource`。业务表三档用同一份 `db/tenant/baseline.sql`。普通租户的数据留在 `public`，靠 `tenant_id` 隔离；VIP 在 `t_{code}`；超级 VIP 在 `fb_{code}` 这个库的 `public`。

登录标识是 `租户ID:用户ID`。各 Schema、各库的用户主键都会从 1 开始，单用用户 ID 会串会话。Sa-Token 默认不允许 loginId 带冒号，配置里打开了 `allow-login-id-colon`。

VIP 从连接池取出连接后设置 `search_path`，归还前恢复成 `public`。否则下一次借到这条连接的普通租户会读到别人的 Schema。

## 模块

| 模块 | 职责 |
| --- | --- |
| `fastboot-common` | `R`、`BizException` 和 SLF4J 门面 |
| `fastboot-starter-web` | 参数校验和异常响应 |
| `fastboot-starter-redis` | Redisson 客户端 |
| `fastboot-starter-security` | Sa-Token，会话写入同一个 Redisson |
| `fastboot-starter-mybatis` | MyBatis-Plus 与 PostgreSQL JDBC |
| `fastboot-starter-tenant` | 路由上下文、混合数据源、行级 SQL |
| `fastboot-module-system` | 控制面表、开通租户 |
| `fastboot-module-auth` | 登录和当前用户 |
| `fastboot-starter-agent` | AgentScope 会话，一次调用组装一个 Agent |
| `fastboot-module-cs` | 客服回复，只调用 Agent 能力 |
| `fastboot-module-wecom` | 企业微信微信客服入口，只调用客服 |
| `fastboot-boot` | 启动入口和 Logback 配置 |

```mermaid
flowchart TB
    WeCom[企业微信智能回复] --> CS[AI 客服]
    CS --> Agent[AgentScope 会话]
    Agent --> Model[DashScope]
```

依赖只向下：`wecom` → `cs` → `agent`。客服不知道企业微信，Agent 不知道客服。构建会拒绝反向的直接依赖。

`POST /api/wecom/kf/messages` 接收已经解密的客户消息，返回回复和是否转人工。模型使用 `fastboot.agent.model`，密钥放在 `DASHSCOPE_API_KEY` 或 `fastboot.agent.api-key`。这一层还不调用企业微信发消息接口，也不保存多轮会话。

新增业务时照着 auth 模块：接口放自己的包，跨模块只调用对方已经公开的端口。租户路由不要在业务里重写。

## 日志

业务代码只调用 SLF4J（`org.slf4j.LoggerFactory`）。运行时实现是 Logback，配置在 `fastboot-boot/src/main/resources/logback-spring.xml`。

控制台、滚动文件 `logs/fastboot.log`、只收 ERROR 的 `logs/fastboot-error.log` 同时输出。文件按天切分，单文件 100MB，保留 30 天，总量不超过 2GB，写出是异步的。默认 INFO。加上 `dev` 或 `local` profile 后，`com.fastboot` 为 DEBUG。Redisson 和 Netty 收到 WARN。Log4j API 与 JUL 经桥接进入 SLF4J，构建会拒绝 Log4j2 实现和其它 SLF4J 绑定。

## 本地启动

```powershell
docker compose up -d
mvn -pl fastboot-boot spring-boot:run
```

`mvn test` 会用 Docker 拉起 PostgreSQL 16 和 Redis 7，跑普通、VIP、超级 VIP 三档开通和登录。

默认账号：租户 `default`，用户 `admin`，密码 `admin123`。这个账号是平台管理员。

```http
POST /api/auth/login
X-Tenant-Code: default
Content-Type: application/json

{"tenantCode":"default","username":"admin","password":"admin123"}
```

响应里的 `tokenName` 是 `Authorization`，`tokenValue` 放到 `Authorization: Bearer <tokenValue>`。

开通租户需要平台管理员：

```http
POST /api/platform/tenants
Authorization: Bearer <token>
X-Tenant-Code: default

{"code":"acme","name":"Acme","mode":"SCHEMA","adminUsername":"admin","adminPassword":"secret12"}
```

`mode` 取 `COLUMN`、`SCHEMA`、`DATABASE`。超级 VIP 会在同一台 PostgreSQL 上 `CREATE DATABASE`，沿用平台账号。`sys_tenant_datasource.password` 目前明文保存，只适合本地开发。

`GET /api/auth/me` 返回当前用户和所在隔离级别。昵称在开通时写成租户编码，用来确认查询没有落到别的库。

## 边界

`baseline.sql` 只在新租户开通时执行。已经开通的租户要改表，需要另做迁移，不能靠重跑这份脚本。

独立库口令、连接池上限和 Schema 回收都按本地开发来写。生产要换成密钥托管，并限制平台管理员接口的网络入口。
