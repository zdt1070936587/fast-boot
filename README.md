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
| `fastboot-module-cs` | 售前和售后回复。参考资料可添加、删除，只调用 Agent 能力 |
| `fastboot-module-wecom` | 企业微信微信客服入口，只调用客服 |
| `fastboot-boot` | 启动入口和 Logback 配置 |
| `fastboot-ui` | React 前端。登录后按绑定的租户进入平台端或企业端 |

```mermaid
flowchart TB
    WeCom[企业微信智能回复] --> CS[AI 客服]
    CS --> Agent[AgentScope 会话]
    Agent --> Model[DashScope]
```

依赖只向下：`wecom` → `cs` → `agent`。客服不知道企业微信，Agent 不知道客服。构建会拒绝反向的直接依赖。

`POST /api/wecom/kf/messages` 接收已经解密的客户消息，按该企业当前的售前、售后资料生成回复，并返回是否转人工。资料接口是 `GET/POST /api/cs/references` 和 `DELETE /api/cs/references/{id}`，场景取 `PRESALE` 或 `AFTERSALE`。企业端也可以用 `POST /api/cs/replies` 拿一句客户消息试回复。模型使用 `fastboot.agent.model`，密钥放在 `DASHSCOPE_API_KEY` 或 `fastboot.agent.api-key`。这一层还不调用企业微信发消息接口，也不保存多轮会话。资料里没有的价格、库存、赔付和订单状态会转人工。

新增业务时照着 auth 模块：接口放自己的包，跨模块只调用对方已经公开的端口。租户路由不要在业务里重写。

## 日志

业务代码只调用 SLF4J（`org.slf4j.LoggerFactory`）。运行时实现是 Logback，配置在 `fastboot-boot/src/main/resources/logback-spring.xml`。

控制台、滚动文件 `logs/fastboot.log`、只收 ERROR 的 `logs/fastboot-error.log` 同时输出。文件按天切分，单文件 100MB，保留 30 天，总量不超过 2GB，写出是异步的。默认 INFO。加上 `dev` 或 `local` profile 后，`com.fastboot` 为 DEBUG。Redisson 和 Netty 收到 WARN。Log4j API 与 JUL 经桥接进入 SLF4J，构建会拒绝 Log4j2 实现和其它 SLF4J 绑定。

## 本地启动

```powershell
docker compose up -d
mvn -pl fastboot-boot spring-boot:run
```

前端在 `fastboot-ui`。开发服务把 `/api` 转到 `127.0.0.1:8080`。

```powershell
cd fastboot-ui
npm install
npm run dev
```

打开 `http://localhost:5173`。用邮箱、手机号或账号登录。只绑定一家可用租户时直接进入；绑定多家时选择要进入的租户。平台管理员进入平台端，其余账号进入企业端。

`mvn test` 会用 Docker 拉起 PostgreSQL 16 和 Redis 7，跑普通、VIP、超级 VIP 三档开通和登录。

默认账号：`admin`，密码 `admin123`。这个账号是平台管理员，启动后只绑定默认租户，会直接进入。

```http
POST /api/auth/login
Content-Type: application/json

{"account":"admin","password":"admin123"}
```

`entered` 为 true 时，`tokenName` 是 `Authorization`，`tokenValue` 放到 `Authorization: Bearer <tokenValue>`，同时带 `X-Tenant-Code`。`entered` 为 false 时还没有会话，响应里的 `chooseToken` 和 `tenants` 用来选定租户：

```http
POST /api/auth/enter
Content-Type: application/json

{"chooseToken":"<chooseToken>","tenantCode":"acme"}
```

同一个账号名、邮箱或手机号只会对应一个人。再次开通时如果这个人已经存在，会绑定新租户，并继续使用原来的密码。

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
