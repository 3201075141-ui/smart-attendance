package com.qingyi.smartattendance.common.exception;

import lombok.Getter;

/**
 * 用户业务异常类
 */
@Getter
public class UserException extends RuntimeException{
    private UserException() {}

    /**
     * 用户不存在异常
     */
    public static class UserNotExistException extends BusinessException {
        public UserNotExistException() {
            super(ErrorCode.USER_NOT_EXIST);
        }

        public UserNotExistException(Long userId) {
            super(ErrorCode.USER_NOT_EXIST, "用户ID不存在: " + userId);
        }

        public UserNotExistException(String username) {
            super(ErrorCode.USER_NOT_EXIST, "用户名不存在: " + username);
        }
    }

    /**
     * 密码错误异常
     */
    public static class PasswordErrorException extends BusinessException {
        public PasswordErrorException() {
            super(ErrorCode.PASSWORD_ERROR);
        }
    }

    /**
     * 密码修改异常
     */
    public static class PasswordUpdateErrorException extends BusinessException {
        public PasswordUpdateErrorException() {
            super(ErrorCode.PASSWORD_UPDATE_ERROR);
        }
        public PasswordUpdateErrorException(String msg) {
            super(ErrorCode.PASSWORD_UPDATE_ERROR, msg);
        }
    }

    /**
     * 密码修改异常
     */
    public static class PasswordProtectionException extends BusinessException {
        public PasswordProtectionException() {
            super(ErrorCode.PASSWORD_PROTECTION_VERIFICATION_FAILED);
        }
    }

    /**
     * 用户已存在异常
     */
    public static class UserIsExistException extends BusinessException {
        public UserIsExistException() {
            super(ErrorCode.USER_IS_EXIST);
        }
        public UserIsExistException(String username) {
            super(ErrorCode.USER_IS_EXIST, "字段已存在：" +username);
        }
    }

    /**
     * 用户状态异常
     */
    public static class UserStatusException extends BusinessException {
        public UserStatusException() {
            super(ErrorCode.USER_STATUS_ERROR);
        }
        public UserStatusException(String status) {
            super(ErrorCode.USER_STATUS_ERROR,"当前状态：" + status);
        }
    }

    /**
     * 非当前用户异常
     */
    public static class NotCurrentUserException extends BusinessException {
        public NotCurrentUserException() {
            super(ErrorCode.NOT_CURRENT_USER);
        }
    }
    /**
     * 非当前用户领导异常
     */
    public static class NotCurrentUserLeaderException extends BusinessException {
        public NotCurrentUserLeaderException() {
            super(ErrorCode.NON_CURRENT_USER_LEADER);
        }
    }
    /**
     * 权限错误异常
     */
    public static class RoleErrorException extends BusinessException {
        public RoleErrorException() {
            super(ErrorCode.ROLE_ERROR);
        }
    }
    /**
     * 用户已请假异常
     */
    public static class UserLeaveException extends BusinessException {
        public UserLeaveException() {
            super(ErrorCode.USER_IS_LEAVE);
        }
    }
    /**
     * 没有下属异常
     */
    public static class NoSubordinatesException extends BusinessException {
        public NoSubordinatesException() {
            super(ErrorCode.NO_SUBORDINATES);
        }
    }
}
