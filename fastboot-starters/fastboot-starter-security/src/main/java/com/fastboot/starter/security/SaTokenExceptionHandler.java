package com.fastboot.starter.security;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.SaTokenException;
import com.fastboot.common.api.R;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class SaTokenExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(SaTokenExceptionHandler.class);

    @ExceptionHandler(NotLoginException.class)
    public ResponseEntity<R<Void>> notLogin(NotLoginException ex) {
        return ResponseEntity.status(401).body(R.fail(401, "未登录"));
    }

    @ExceptionHandler(SaTokenException.class)
    public ResponseEntity<R<Void>> saToken(SaTokenException ex) {
        log.error("Sa-Token 拒绝请求: {}", ex.getMessage(), ex);
        return ResponseEntity.status(403).body(R.fail(403, "没有权限"));
    }
}
