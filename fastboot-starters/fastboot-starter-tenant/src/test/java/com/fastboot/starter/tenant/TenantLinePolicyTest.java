package com.fastboot.starter.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TenantLinePolicyTest {

    private final List<String> ignored = List.of("sys_tenant");

    @Test
    void columnTablesKeepTheTenantPredicate() {
        TenantRoute route = new TenantRoute(1, "basic", IsolationMode.COLUMN, "public", null);
        assertFalse(TenantLinePolicy.ignore(route, "public.sys_user", ignored));
        assertTrue(TenantLinePolicy.ignore(route, "\"sys_tenant\"", ignored));
    }

    @Test
    void schemaAndDatabaseSkipThePredicate() {
        TenantRoute schema = new TenantRoute(2, "acme", IsolationMode.SCHEMA, "t_acme", null);
        TenantRoute database = new TenantRoute(3, "vip", IsolationMode.DATABASE, "public", "ds_vip");
        assertTrue(TenantLinePolicy.ignore(schema, "sys_user", ignored));
        assertTrue(TenantLinePolicy.ignore(database, "sys_user", ignored));
    }

    @Test
    void missingRouteDoesNotSkipBusinessTables() {
        assertFalse(TenantLinePolicy.ignore(null, "sys_user", ignored));
    }
}
