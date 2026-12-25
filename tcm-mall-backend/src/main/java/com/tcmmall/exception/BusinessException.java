package com.tcmmall.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public static void require(boolean condition, int code, String message) {
        if (!condition) {
            throw new BusinessException(code, message);
        }
    }

    public static <T> T found(T entity, String name) {
        require(entity != null, 404, name + "不存在");
        return entity;
    }

    public static void checkOwner(Long ownerId, Long currentUserId) {
        require(ownerId != null && ownerId.equals(currentUserId), 403, "无权限访问");
    }
}
