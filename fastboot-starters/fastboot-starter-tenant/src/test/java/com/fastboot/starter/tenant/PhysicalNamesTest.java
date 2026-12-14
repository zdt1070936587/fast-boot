package com.fastboot.starter.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fastboot.common.error.BizException;
import org.junit.jupiter.api.Test;

class PhysicalNamesTest {

    @Test
    void buildsSchemaAndDatabaseFromCode() {
        assertEquals("t_acme", PhysicalNames.schema("acme"));
        assertEquals("fb_acme", PhysicalNames.database("acme"));
        assertEquals("ds_acme", PhysicalNames.datasourceKey("acme"));
    }

    @Test
    void rejectsReservedAndUnsafeCodes() {
        assertThrows(BizException.class, () -> PhysicalNames.requireCode("default"));
        assertThrows(BizException.class, () -> PhysicalNames.requireCode("Public"));
        assertThrows(BizException.class, () -> PhysicalNames.requireCode("acme-1"));
        assertThrows(BizException.class, () -> PhysicalNames.requireSchema("public"));
        assertThrows(BizException.class, () -> PhysicalNames.requireDatabase("fastboot"));
    }
}
