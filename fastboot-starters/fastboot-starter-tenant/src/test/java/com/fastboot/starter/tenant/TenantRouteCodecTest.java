package com.fastboot.starter.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TenantRouteCodecTest {

    @Test
    void roundTripKeepsNullDatasource() {
        TenantRoute route = new TenantRoute(7, "acme", IsolationMode.SCHEMA, "t_acme", null);
        assertEquals(route, TenantRouteCodec.decode(TenantRouteCodec.encode(route)));
    }
}
