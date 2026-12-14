package com.fastboot.boot;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class LoggingBindingTest {

    @Test
    void bindsSlf4jToLogback() {
        Logger log = LoggerFactory.getLogger(LoggingBindingTest.class);
        assertTrue(log.getClass().getName().startsWith("ch.qos.logback"), log.getClass().getName());
        assertTrue(
                LoggerFactory.getILoggerFactory().getClass().getName().startsWith("ch.qos.logback"),
                LoggerFactory.getILoggerFactory().getClass().getName());
    }
}
