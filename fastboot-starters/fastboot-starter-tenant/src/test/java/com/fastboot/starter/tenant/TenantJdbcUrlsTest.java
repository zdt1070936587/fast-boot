package com.fastboot.starter.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fastboot.common.error.BizException;
import org.junit.jupiter.api.Test;

class TenantJdbcUrlsTest {

    @Test
    void replacesDatabaseAndKeepsQuery() {
        assertEquals(
                "jdbc:postgresql://localhost:5432/fb_acme?sslmode=disable",
                TenantJdbcUrls.withDatabase(
                        "jdbc:postgresql://localhost:5432/fastboot?sslmode=disable", "fb_acme"));
    }

    @Test
    void rejectsUnknownUrls() {
        assertThrows(BizException.class, () -> TenantJdbcUrls.withDatabase("jdbc:mysql://localhost/fastboot", "fb_acme"));
    }
}
