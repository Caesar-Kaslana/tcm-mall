package com.tcmmall.controller;

import com.tcmmall.exception.BusinessException;
import com.tcmmall.vo.Result;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> business(BusinessException ex) {
        return error(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<Result<Void>> validation(BindException ex) {
        var field = ex.getFieldError();
        return error(400, field == null ? "请求参数有误" : field.getField() + " " + field.getDefaultMessage());
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Result<Void>> invalidParameter(Exception ex) {
        return error(400, "请求参数有误");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> badJson() {
        return error(400, "请求体为空或 JSON 格式有误");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> uploadLimit() {
        return error(413, "图片不能超过5MB");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Result<Void>> duplicate() {
        return error(409, "记录已存在，请勿重复提交");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> integrity() {
        return error(409, "数据不符合约束或仍有关联记录");
    }

    @ExceptionHandler(TransientDataAccessException.class)
    public ResponseEntity<Result<Void>> conflict(TransientDataAccessException ex) {
        log.warn("数据库操作暂时不可用，类型 {}", ex.getClass().getSimpleName());
        return error(409, "数据正在更新，请稍后重试");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> unexpected(Exception ex) {
        if (ex instanceof ErrorResponse failure) {
            int status = failure.getStatusCode().value();
            return error(status, switch (status) {
                case 404 -> "资源不存在";
                case 405 -> "请求方法不支持";
                case 415 -> "请求内容类型不支持";
                default -> "请求无法处理";
            });
        }
        log.error("服务器内部错误", ex);
        return error(500, "服务器内部错误");
    }

    private ResponseEntity<Result<Void>> error(int code, String message) {
        return ResponseEntity.status(code).contentType(MediaType.APPLICATION_JSON).body(Result.error(code, message));
    }
}
