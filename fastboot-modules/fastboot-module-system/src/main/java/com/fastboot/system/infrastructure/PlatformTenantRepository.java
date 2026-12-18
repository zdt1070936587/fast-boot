package com.fastboot.system.infrastructure;

import com.fastboot.starter.tenant.IsolationMode;
import com.fastboot.starter.tenant.PlatformDataSource;
import com.fastboot.starter.tenant.SearchPath;
import com.fastboot.starter.tenant.TenantDataSourceSpec;
import com.fastboot.starter.tenant.TenantRoute;
import com.fastboot.system.interfaces.dto.TenantProfile;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class PlatformTenantRepository {

    private final PlatformDataSource platform;

    public PlatformTenantRepository(PlatformDataSource platform) {
        this.platform = platform;
    }

    public Optional<TenantRoute> findEnabledByCode(String code) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select id, code, isolation_mode, schema_name, datasource_key
                            from sys_tenant
                            where code = ? and status = 'ENABLED'
                            """)) {
                statement.setString(1, code);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(
                            new TenantRoute(
                                    rs.getLong("id"),
                                    rs.getString("code"),
                                    IsolationMode.valueOf(rs.getString("isolation_mode")),
                                    rs.getString("schema_name"),
                                    rs.getString("datasource_key")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public TenantDataSourceSpec findDataSource(String datasourceKey) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select jdbc_url, username, password, pool_max
                            from sys_tenant_datasource
                            where datasource_key = ? and status = 'ENABLED'
                            """)) {
                statement.setString(1, datasourceKey);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("独立数据源不存在");
                    }
                    return new TenantDataSourceSpec(
                            rs.getString("jdbc_url"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getInt("pool_max"));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public long insertTenant(
            Connection connection,
            String code,
            String name,
            IsolationMode mode,
            String schemaName,
            String datasourceKey)
            throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement(
                        """
                        insert into sys_tenant (code, name, isolation_mode, schema_name, datasource_key, status)
                        values (?, ?, ?, ?, ?, 'ENABLED')
                        returning id
                        """)) {
            statement.setString(1, code);
            statement.setString(2, name);
            statement.setString(3, mode.name());
            statement.setString(4, schemaName);
            if (datasourceKey == null) {
                statement.setNull(5, Types.VARCHAR);
            } else {
                statement.setString(5, datasourceKey);
            }
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("开通租户未返回主键");
                }
                return rs.getLong(1);
            }
        }
    }

    public void insertDatasource(
            Connection connection,
            long tenantId,
            String datasourceKey,
            String jdbcUrl,
            String username,
            String password,
            int poolMax)
            throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement(
                        """
                        insert into sys_tenant_datasource
                            (tenant_id, datasource_key, jdbc_url, username, password, pool_max, status)
                        values (?, ?, ?, ?, ?, ?, 'ENABLED')
                        """)) {
            statement.setLong(1, tenantId);
            statement.setString(2, datasourceKey);
            statement.setString(3, jdbcUrl);
            statement.setString(4, username);
            statement.setString(5, password);
            statement.setInt(6, poolMax);
            statement.executeUpdate();
        }
    }

    public long insertUser(
            Connection connection,
            long tenantId,
            String username,
            String passwordHash,
            String nickname,
            boolean platformAdmin)
            throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement(
                        """
                        insert into sys_user (tenant_id, username, password_hash, nickname, platform_admin, status)
                        values (?, ?, ?, ?, ?, 'ENABLED')
                        returning id
                        """)) {
            statement.setLong(1, tenantId);
            statement.setString(2, username);
            statement.setString(3, passwordHash);
            statement.setString(4, nickname);
            statement.setBoolean(5, platformAdmin);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("创建用户未返回主键");
                }
                return rows.getLong(1);
            }
        }
    }

    /**
     * 列出控制面上的全部租户，包含已停用的。按主键升序，默认租户在最前。
     *
     * @return 租户档案
     */
    public List<TenantProfile> list() {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select id, code, name, isolation_mode, schema_name, datasource_key, status, created_at
                            from sys_tenant
                            order by id
                            """)) {
                try (ResultSet rows = statement.executeQuery()) {
                    List<TenantProfile> tenants = new ArrayList<>();
                    while (rows.next()) {
                        tenants.add(mapProfile(rows));
                    }
                    return tenants;
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * 按编码读取租户，停用的也返回。
     *
     * @param code 租户编码
     * @return 租户档案；不存在时为空
     */
    public Optional<TenantProfile> findByCode(String code) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select id, code, name, isolation_mode, schema_name, datasource_key, status, created_at
                            from sys_tenant
                            where code = ?
                            """)) {
                statement.setString(1, code);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(mapProfile(rows));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * 修改名称和状态。隔离方式在开通时确定，这里不改。
     *
     * @param code 租户编码
     * @param name 新名称
     * @param status ENABLED 或 DISABLED
     * @return 是否更新到一行
     */
    public boolean updateProfile(String code, String name, String status) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            "update sys_tenant set name = ?, status = ? where code = ?")) {
                statement.setString(1, name);
                statement.setString(2, status);
                statement.setString(3, code);
                return statement.executeUpdate() == 1;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static TenantProfile mapProfile(ResultSet rows) throws SQLException {
        OffsetDateTime createdAt = rows.getObject("created_at", OffsetDateTime.class);
        return new TenantProfile(
                rows.getLong("id"),
                rows.getString("code"),
                rows.getString("name"),
                rows.getString("isolation_mode"),
                rows.getString("schema_name"),
                rows.getString("datasource_key"),
                rows.getString("status"),
                createdAt.toInstant());
    }

    public void deleteByCode(String code) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement datasource =
                    connection.prepareStatement(
                            "delete from sys_tenant_datasource where tenant_id in (select id from sys_tenant where code = ?)")) {
                datasource.setString(1, code);
                datasource.executeUpdate();
            }
            try (PreparedStatement tenant = connection.prepareStatement("delete from sys_tenant where code = ?")) {
                tenant.setString(1, code);
                tenant.executeUpdate();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
