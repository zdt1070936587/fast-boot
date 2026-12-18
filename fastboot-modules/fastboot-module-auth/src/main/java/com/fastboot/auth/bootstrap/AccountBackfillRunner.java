package com.fastboot.auth.bootstrap;

import com.fastboot.auth.application.AccountRegistry;
import com.fastboot.starter.tenant.PlatformDataSource;
import com.fastboot.starter.tenant.SearchPath;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 把已经存在的租户用户补进登录账号。同一个账号名只建一个人，并绑定到他出现过的每家租户。
 *
 * @author zhaodt
 * @date 2026-12-15
 */
@Component
@Order(2)
@DependsOn("flyway")
public class AccountBackfillRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AccountBackfillRunner.class);

    private final PlatformDataSource platform;
    private final AccountRegistry accounts;

    /**
     * @param platform 控制面连接
     * @param accounts 登录账号
     */
    public AccountBackfillRunner(PlatformDataSource platform, AccountRegistry accounts) {
        this.platform = platform;
        this.accounts = accounts;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select id, code, isolation_mode, schema_name, datasource_key
                            from public.sys_tenant
                            order by id
                            """)) {
                try (ResultSet tenants = statement.executeQuery()) {
                    while (tenants.next()) {
                        backfillTenant(
                                tenants.getLong("id"),
                                tenants.getString("isolation_mode"),
                                tenants.getString("schema_name"),
                                tenants.getString("datasource_key"));
                    }
                }
            }
        }
    }

    private void backfillTenant(long tenantId, String mode, String schemaName, String datasourceKey) {
        try {
            if ("DATABASE".equals(mode)) {
                backfillDatabase(tenantId, datasourceKey);
                return;
            }
            try (Connection connection = platform.hikari().getConnection()) {
                SearchPath.reset(connection);
                try {
                    if ("SCHEMA".equals(mode)) {
                        SearchPath.set(connection, schemaName);
                    }
                    bindUsers(connection, tenantId);
                } finally {
                    SearchPath.reset(connection);
                }
            }
        } catch (SQLException ex) {
            log.warn("补齐租户 {} 的登录账号失败", tenantId, ex);
        }
    }

    private void backfillDatabase(long tenantId, String datasourceKey) throws SQLException {
        String jdbcUrl;
        String username;
        String password;
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select jdbc_url, username, password
                            from public.sys_tenant_datasource
                            where datasource_key = ? and status = 'ENABLED'
                            """)) {
                statement.setString(1, datasourceKey);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        return;
                    }
                    jdbcUrl = rows.getString("jdbc_url");
                    username = rows.getString("username");
                    password = rows.getString("password");
                }
            }
        }
        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password)) {
            bindUsers(connection, tenantId);
        }
    }

    private void bindUsers(Connection userConnection, long tenantId) throws SQLException {
        try (PreparedStatement statement =
                userConnection.prepareStatement(
                        """
                        select id, username, password_hash, nickname
                        from sys_user
                        where tenant_id = ?
                        order by id
                        """)) {
            statement.setLong(1, tenantId);
            try (ResultSet users = statement.executeQuery()) {
                while (users.next()) {
                    try (Connection account = platform.hikari().getConnection()) {
                        SearchPath.reset(account);
                        accounts.bind(
                                account,
                                tenantId,
                                users.getLong("id"),
                                users.getString("username"),
                                null,
                                null,
                                users.getString("password_hash"),
                                users.getString("nickname"));
                    }
                }
            }
        }
    }
}
