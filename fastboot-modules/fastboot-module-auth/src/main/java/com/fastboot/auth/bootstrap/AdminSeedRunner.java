package com.fastboot.auth.bootstrap;

import com.fastboot.auth.config.BootstrapProperties;
import com.fastboot.starter.tenant.PlatformDataSource;
import com.fastboot.starter.tenant.SearchPath;
import java.sql.Connection;
import java.sql.PreparedStatement;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@DependsOn("flyway")
public class AdminSeedRunner implements ApplicationRunner {

    private final PlatformDataSource platform;
    private final PasswordEncoder passwordEncoder;
    private final BootstrapProperties properties;

    public AdminSeedRunner(
            PlatformDataSource platform, PasswordEncoder passwordEncoder, BootstrapProperties properties) {
        this.platform = platform;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String hash = passwordEncoder.encode(properties.getAdminPassword());
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            insert into sys_user (tenant_id, username, password_hash, nickname, platform_admin, status)
                            select t.id, ?, ?, ?, true, 'ENABLED'
                            from sys_tenant t
                            where t.code = ?
                              and not exists (
                                select 1 from sys_user u where u.tenant_id = t.id and u.username = ?
                              )
                            """)) {
                statement.setString(1, properties.getAdminUsername());
                statement.setString(2, hash);
                statement.setString(3, properties.getAdminNickname());
                statement.setString(4, properties.getTenantCode());
                statement.setString(5, properties.getAdminUsername());
                statement.executeUpdate();
            }
        }
    }
}
