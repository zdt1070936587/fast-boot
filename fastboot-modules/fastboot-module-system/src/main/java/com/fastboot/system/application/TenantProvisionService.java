package com.fastboot.system.application;

import com.fastboot.auth.application.AccountRegistry;
import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.IsolationMode;
import com.fastboot.starter.tenant.PhysicalNames;
import com.fastboot.starter.tenant.PlatformDataSource;
import com.fastboot.starter.tenant.SearchPath;
import com.fastboot.starter.tenant.TenantJdbcUrls;
import com.fastboot.starter.tenant.TenantProperties;
import com.fastboot.starter.tenant.TenantRouteLookup;
import com.fastboot.system.infrastructure.PlatformTenantRepository;
import com.fastboot.system.infrastructure.TenantBaseline;
import com.fastboot.system.interfaces.dto.CreateTenantRequest;
import com.fastboot.system.interfaces.dto.TenantResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class TenantProvisionService {

    private static final Logger log = LoggerFactory.getLogger(TenantProvisionService.class);

    private final PlatformDataSource platform;
    private final PlatformTenantRepository repository;
    private final TenantBaseline baseline;
    private final TenantRouteLookup routeLookup;
    private final PasswordEncoder passwordEncoder;
    private final DataSourceProperties dataSourceProperties;
    private final TenantProperties tenantProperties;
    private final AccountRegistry accounts;

    public TenantProvisionService(
            PlatformDataSource platform,
            PlatformTenantRepository repository,
            TenantBaseline baseline,
            TenantRouteLookup routeLookup,
            PasswordEncoder passwordEncoder,
            DataSourceProperties dataSourceProperties,
            TenantProperties tenantProperties,
            AccountRegistry accounts) {
        this.platform = platform;
        this.repository = repository;
        this.baseline = baseline;
        this.routeLookup = routeLookup;
        this.passwordEncoder = passwordEncoder;
        this.dataSourceProperties = dataSourceProperties;
        this.tenantProperties = tenantProperties;
        this.accounts = accounts;
    }

    public TenantResponse open(CreateTenantRequest request) {
        PhysicalNames.requireCode(request.code());
        TenantResponse response =
                switch (request.mode()) {
                    case COLUMN -> openColumn(request);
                    case SCHEMA -> openSchema(request);
                    case DATABASE -> openDatabase(request);
                };
        routeLookup.evict(request.code());
        return response;
    }

    private TenantResponse openColumn(CreateTenantRequest request) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            connection.setAutoCommit(false);
            try {
                long id =
                        repository.insertTenant(
                                connection, request.code(), request.name(), IsolationMode.COLUMN, "public", null);
                createAdmin(connection, connection, id, request);
                connection.commit();
                return response(id, request, "public", null);
            } catch (Exception ex) {
                connection.rollback();
                throw translate(ex);
            }
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    private TenantResponse openSchema(CreateTenantRequest request) {
        String schema = PhysicalNames.schema(request.code());
        try {
            createSchema(schema);
        } catch (SQLException ex) {
            throw translate(ex);
        }
        long id = -1;
        try {
            try (Connection connection = platform.hikari().getConnection()) {
                SearchPath.reset(connection);
                id =
                        repository.insertTenant(
                                connection, request.code(), request.name(), IsolationMode.SCHEMA, schema, null);
            }
            try (Connection connection = platform.hikari().getConnection()) {
                try {
                    SearchPath.set(connection, schema);
                    baseline.apply(connection);
                    connection.setAutoCommit(false);
                    try {
                        createAdmin(connection, connection, id, request);
                        connection.commit();
                    } catch (Exception ex) {
                        connection.rollback();
                        throw ex;
                    }
                } finally {
                    SearchPath.reset(connection);
                }
            }
            return response(id, request, schema, null);
        } catch (Exception ex) {
            if (id > 0) {
                deleteQuietly(request.code());
            }
            dropSchemaQuietly(schema);
            throw translate(ex);
        }
    }

    private TenantResponse openDatabase(CreateTenantRequest request) {
        String database = PhysicalNames.database(request.code());
        String key = PhysicalNames.datasourceKey(request.code());
        String jdbcUrl = TenantJdbcUrls.withDatabase(dataSourceProperties.getUrl(), database);
        try {
            createDatabase(database);
        } catch (SQLException ex) {
            throw translate(ex);
        }
        long id = -1;
        try {
            try (Connection connection = platform.hikari().getConnection()) {
                SearchPath.reset(connection);
                connection.setAutoCommit(false);
                try {
                    id =
                            repository.insertTenant(
                                    connection,
                                    request.code(),
                                    request.name(),
                                    IsolationMode.DATABASE,
                                    "public",
                                    key);
                    repository.insertDatasource(
                            connection,
                            id,
                            key,
                            jdbcUrl,
                            dataSourceProperties.getUsername(),
                            dataSourceProperties.getPassword(),
                            tenantProperties.getDedicatedPoolSize());
                    connection.commit();
                } catch (Exception ex) {
                    connection.rollback();
                    throw ex;
                }
            }
            try (Connection connection =
                    DriverManager.getConnection(
                            jdbcUrl, dataSourceProperties.getUsername(), dataSourceProperties.getPassword())) {
                baseline.apply(connection);
                CreatedAdmin admin = insertAdmin(connection, id, request);
                try (Connection account = platform.hikari().getConnection()) {
                    SearchPath.reset(account);
                    accounts.bind(
                            account,
                            id,
                            admin.userId(),
                            request.adminUsername(),
                            request.adminEmail(),
                            request.adminPhone(),
                            admin.passwordHash(),
                            request.code());
                }
            }
            return response(id, request, "public", key);
        } catch (Exception ex) {
            deleteQuietly(request.code());
            dropDatabaseQuietly(database);
            throw translate(ex);
        }
    }

    private void createAdmin(
            Connection userConnection, Connection accountConnection, long tenantId, CreateTenantRequest request)
            throws SQLException {
        CreatedAdmin admin = insertAdmin(userConnection, tenantId, request);
        accounts.bind(
                accountConnection,
                tenantId,
                admin.userId(),
                request.adminUsername(),
                request.adminEmail(),
                request.adminPhone(),
                admin.passwordHash(),
                request.code());
    }

    private CreatedAdmin insertAdmin(Connection connection, long tenantId, CreateTenantRequest request)
            throws SQLException {
        String hash = passwordEncoder.encode(request.adminPassword());
        long userId =
                repository.insertUser(connection, tenantId, request.adminUsername(), hash, request.code(), false);
        return new CreatedAdmin(userId, hash);
    }

    private record CreatedAdmin(long userId, String passwordHash) {}

    private TenantResponse response(long id, CreateTenantRequest request, String schema, String datasourceKey) {
        return new TenantResponse(id, request.code(), request.name(), request.mode(), schema, datasourceKey);
    }

    private void createSchema(String schema) throws SQLException {
        String name = PhysicalNames.requireSchema(schema);
        try (Connection connection = platform.hikari().getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("create schema " + name);
        }
    }

    private void createDatabase(String database) throws SQLException {
        String name = PhysicalNames.requireDatabase(database);
        try (Connection connection =
                DriverManager.getConnection(
                        dataSourceProperties.getUrl(),
                        dataSourceProperties.getUsername(),
                        dataSourceProperties.getPassword())) {
            connection.setAutoCommit(true);
            try (Statement statement = connection.createStatement()) {
                statement.execute("create database " + name);
            }
        }
    }

    private void dropSchemaQuietly(String schema) {
        try (Connection connection = platform.hikari().getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("drop schema if exists " + PhysicalNames.requireSchema(schema) + " cascade");
        } catch (Exception ex) {
            log.warn("回收 Schema 失败: {}", schema, ex);
        }
    }

    private void dropDatabaseQuietly(String database) {
        try (Connection connection =
                        DriverManager.getConnection(
                                dataSourceProperties.getUrl(),
                                dataSourceProperties.getUsername(),
                                dataSourceProperties.getPassword());
                Statement statement = connection.createStatement()) {
            connection.setAutoCommit(true);
            statement.execute(
                    "drop database if exists " + PhysicalNames.requireDatabase(database) + " with (force)");
        } catch (Exception ex) {
            log.warn("回收数据库失败: {}", database, ex);
        }
    }

    private void deleteQuietly(String code) {
        try {
            repository.deleteByCode(code);
        } catch (RuntimeException ex) {
            log.warn("回收租户登记失败: {}", code, ex);
        }
    }

    private RuntimeException translate(Exception ex) {
        if (ex instanceof BizException biz) {
            return biz;
        }
        if (ex instanceof DuplicateKeyException || sqlState(ex, "23505")) {
            return new BizException(409, "租户编码已存在");
        }
        if (sqlState(ex, "42P04") || sqlState(ex, "42P06")) {
            return new BizException(409, "租户的 Schema 或数据库已存在");
        }
        log.error("开通租户失败", ex);
        return new BizException(500, "开通租户失败");
    }

    private static boolean sqlState(Throwable ex, String state) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof SQLException sql && state.equals(sql.getSQLState())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
