package com.fastboot.starter.tenant;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class SearchPath {

    private SearchPath() {}

    public static void set(Connection connection, String path) throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement("select set_config('search_path', ?, false)")) {
            statement.setString(1, path);
            statement.execute();
        }
    }

    public static void reset(Connection connection) throws SQLException {
        set(connection, "public");
    }
}
