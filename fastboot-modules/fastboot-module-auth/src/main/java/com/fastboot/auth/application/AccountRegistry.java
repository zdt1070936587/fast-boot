package com.fastboot.auth.application;

import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.PlatformDataSource;
import com.fastboot.starter.tenant.SearchPath;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * 控制面上的登录账号。一个人可以绑定多家租户，邮箱、手机号和账号都唯一。
 *
 * <p>密码只放在这里。租户库里的用户行仍保留，用来进入对应的数据面。
 *
 * @author zhaodt
 * @date 2026-12-15
 */
@Component
public class AccountRegistry {

    private final PlatformDataSource platform;

    /**
     * @param platform 控制面连接，账号表只写在基础库 public
     */
    public AccountRegistry(PlatformDataSource platform) {
        this.platform = platform;
    }

    /**
     * 用账号、邮箱或手机号找到一个人。
     *
     * @param login 用户输入的登录名
     * @return 账号；不存在时为空
     */
    public Optional<Account> findByLogin(String login) {
        String value = login.trim();
        String email = value.toLowerCase();
        String phone = digits(value);
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select id, password_hash, nickname, status
                            from public.sys_account
                            where username = ? or email = ? or phone = ?
                            """)) {
                statement.setString(1, value);
                statement.setString(2, email);
                statement.setString(3, phone.isEmpty() ? value : phone);
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        return Optional.empty();
                    }
                    Account account = mapAccount(rows);
                    if (rows.next()) {
                        throw new BizException(401, "账号或密码错误");
                    }
                    return Optional.of(account);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * 列出这个账号仍可进入的租户。已停用的租户不返回。
     *
     * @param accountId 账号主键
     * @return 绑定关系，按租户主键升序
     */
    public List<BoundTenant> listEnabled(long accountId) {
        try (Connection connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            """
                            select t.id, t.code, t.name, t.isolation_mode, b.user_id
                            from public.sys_account_tenant b
                            join public.sys_tenant t on t.id = b.tenant_id
                            where b.account_id = ? and t.status = 'ENABLED'
                            order by t.id
                            """)) {
                statement.setLong(1, accountId);
                try (ResultSet rows = statement.executeQuery()) {
                    List<BoundTenant> tenants = new ArrayList<>();
                    while (rows.next()) {
                        tenants.add(
                                new BoundTenant(
                                        rows.getLong("id"),
                                        rows.getLong("user_id"),
                                        rows.getString("code"),
                                        rows.getString("name"),
                                        rows.getString("isolation_mode")));
                    }
                    return tenants;
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * 把租户里的一个用户绑到登录账号上。账号不存在就创建，已存在则沿用原来的密码。
     *
     * @param connection 基础库连接。调用方决定是否提交事务
     * @param tenantId 租户主键
     * @param userId 该租户数据面里的用户主键
     * @param username 登录账号
     * @param email 邮箱，可空
     * @param phone 手机号，可空
     * @param passwordHash 新建账号时使用的密码哈希
     * @param nickname 新建账号时的昵称
     */
    public void bind(
            Connection connection,
            long tenantId,
            long userId,
            String username,
            String email,
            String phone,
            String passwordHash,
            String nickname)
            throws SQLException {
        String normalizedEmail = normalizeEmail(email);
        String normalizedPhone = normalizePhone(phone);
        String normalizedUsername = username.trim();
        Long accountId = resolveAccount(connection, normalizedUsername, normalizedEmail, normalizedPhone);
        if (accountId == null) {
            accountId = insertAccount(connection, normalizedUsername, normalizedEmail, normalizedPhone, passwordHash, nickname);
        }
        try (PreparedStatement statement =
                connection.prepareStatement(
                        """
                        insert into public.sys_account_tenant (account_id, tenant_id, user_id)
                        values (?, ?, ?)
                        on conflict (account_id, tenant_id) do nothing
                        """)) {
            statement.setLong(1, accountId);
            statement.setLong(2, tenantId);
            statement.setLong(3, userId);
            statement.executeUpdate();
        }
    }

    private Long resolveAccount(Connection connection, String username, String email, String phone)
            throws SQLException {
        Long byUsername = findId(connection, "username", username);
        Long byEmail = email == null ? null : findId(connection, "email", email);
        Long byPhone = phone == null ? null : findId(connection, "phone", phone);
        Long resolved = byUsername;
        resolved = same(resolved, byEmail);
        resolved = same(resolved, byPhone);
        return resolved;
    }

    private static Long same(Long current, Long next) {
        if (next == null) {
            return current;
        }
        if (current == null) {
            return next;
        }
        if (!current.equals(next)) {
            throw new BizException(409, "邮箱、手机号和账号不属于同一个人");
        }
        return current;
    }

    private Long findId(Connection connection, String column, String value) throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement("select id from public.sys_account where " + column + " = ?")) {
            statement.setString(1, value);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return null;
                }
                return rows.getLong("id");
            }
        }
    }

    private long insertAccount(
            Connection connection,
            String username,
            String email,
            String phone,
            String passwordHash,
            String nickname)
            throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement(
                        """
                        insert into public.sys_account (username, email, phone, password_hash, nickname, status)
                        values (?, ?, ?, ?, ?, 'ENABLED')
                        returning id
                        """)) {
            statement.setString(1, username);
            setNullable(statement, 2, email);
            setNullable(statement, 3, phone);
            statement.setString(4, passwordHash);
            statement.setString(5, nickname);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("创建账号未返回主键");
                }
                return rows.getLong(1);
            }
        }
    }

    private static Account mapAccount(ResultSet rows) throws SQLException {
        return new Account(
                rows.getLong("id"),
                rows.getString("password_hash"),
                rows.getString("nickname"),
                rows.getString("status"));
    }

    private static void setNullable(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String value = email.trim().toLowerCase();
        if (value.length() > 128 || !value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new BizException(400, "邮箱格式不正确");
        }
        return value;
    }

    private static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String value = digits(phone);
        if (!value.matches("1[3-9]\\d{9}")) {
            throw new BizException(400, "手机号格式不正确");
        }
        return value;
    }

    private static String digits(String value) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current >= '0' && current <= '9') {
                digits.append(current);
            }
        }
        return digits.toString();
    }

    /**
     * 控制面账号。
     *
     * @param id 主键
     * @param passwordHash 密码哈希
     * @param nickname 昵称
     * @param status ENABLED 或 DISABLED
     */
    public record Account(long id, String passwordHash, String nickname, String status) {}

    /**
     * 账号和一家可用租户的绑定。
     *
     * @param tenantId 租户主键
     * @param userId 租户数据面里的用户主键
     * @param code 租户编码
     * @param name 租户名称
     * @param mode 隔离方式
     */
    public record BoundTenant(long tenantId, long userId, String code, String name, String mode) {}
}
