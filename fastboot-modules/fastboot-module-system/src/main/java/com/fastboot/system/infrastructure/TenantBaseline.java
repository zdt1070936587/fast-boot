package com.fastboot.system.infrastructure;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

@Component
public class TenantBaseline {

    public void apply(Connection connection) throws SQLException {
        ScriptUtils.executeSqlScript(
                connection,
                new EncodedResource(new ClassPathResource("db/tenant/baseline.sql"), StandardCharsets.UTF_8));
    }
}
