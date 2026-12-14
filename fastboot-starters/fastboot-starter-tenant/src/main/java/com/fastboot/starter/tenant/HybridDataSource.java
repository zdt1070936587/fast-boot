package com.fastboot.starter.tenant;

import com.fastboot.common.error.BizException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.jdbc.datasource.AbstractDataSource;

/**
 * 普通和 VIP 共用平台池，超级 VIP 切到独立池。
 * VIP 的 search_path 必须在归还连接前恢复，否则下一次借到这条连接的普通租户会读到别人的 Schema。
 */
public final class HybridDataSource extends AbstractDataSource {

    private final DataSource platform;
    private final TenantDataSourceRegistry registry;

    public HybridDataSource(DataSource platform, TenantDataSourceRegistry registry) {
        this.platform = platform;
        this.registry = registry;
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return getConnection();
    }

    @Override
    public Connection getConnection() throws SQLException {
        TenantRoute route = TenantContext.route();
        DataSource target = platform;
        if (route != null && route.mode() == IsolationMode.DATABASE) {
            if (route.datasourceKey() == null || route.datasourceKey().isBlank()) {
                throw new BizException(500, "租户未绑定独立数据源");
            }
            target = registry.get(route.datasourceKey());
        }
        Connection connection = target.getConnection();
        try {
            if (route != null && route.mode() == IsolationMode.SCHEMA) {
                String schema = PhysicalNames.requireSchema(route.schemaName());
                SearchPath.set(connection, schema + ", public");
                return resetting(connection);
            }
            if (target == platform) {
                SearchPath.reset(connection);
            }
            return connection;
        } catch (RuntimeException | SQLException ex) {
            closeQuietly(connection, ex);
            throw ex;
        }
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        if (iface.isInstance(this)) {
            return iface.cast(this);
        }
        return platform.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        return iface.isInstance(this) || platform.isWrapperFor(iface);
    }

    private static Connection resetting(Connection connection) {
        return (Connection)
                Proxy.newProxyInstance(
                        Connection.class.getClassLoader(),
                        new Class<?>[] {Connection.class},
                        (proxy, method, args) -> {
                            if ("close".equals(method.getName())) {
                                try {
                                    SearchPath.reset(connection);
                                } catch (SQLException ignored) {
                                    // 归还前尽量恢复；关闭仍然要执行。
                                }
                            }
                            return invoke(connection, method, args);
                        });
    }

    private static Object invoke(Connection connection, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(connection, args);
        } catch (InvocationTargetException ex) {
            throw ex.getCause();
        }
    }

    private static void closeQuietly(Connection connection, Exception primary) {
        try {
            connection.close();
        } catch (SQLException ex) {
            primary.addSuppressed(ex);
        }
    }
}
