package com.fastboot.starter.web;

import com.fastboot.common.api.R;
import com.fastboot.common.error.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<R<Void>> biz(BizException ex) {
        return ResponseEntity.status(ex.status()).body(R.fail(ex.status(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<R<Void>> validation(MethodArgumentNotValidException ex) {
        String message =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(error -> error.getField() + " " + error.getDefaultMessage())
                        .findFirst()
                        .orElse("参数不合法");
        return ResponseEntity.badRequest().body(R.fail(400, message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<R<Void>> unreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(R.fail(400, "参数格式不正确"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> fallback(Exception ex) {
        BizException biz = findBiz(ex);
        if (biz != null) {
            return biz(biz);
        }
        if (ex instanceof ErrorResponse error) {
            int code = error.getStatusCode().value();
            if (code >= 400 && code < 500) {
                return ResponseEntity.status(code).body(R.fail(code, "请求无法处理"));
            }
        }
        log.error("未处理异常", ex);
        return ResponseEntity.internalServerError().body(R.fail(500, "服务器内部错误"));
    }

    private static BizException findBiz(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof BizException biz) {
                return biz;
            }
            current = current.getCause();
        }
        return null;
    }
}
