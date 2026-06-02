package com.qingyi.smartattendance.common.exception;

public class CalendarException extends RuntimeException{
    private CalendarException() {}
    /**
     * 日历不存在异常
     */
    public static class CalendarNotExistException extends BusinessException {
        public CalendarNotExistException() {
            super(ErrorCode.CALENDAR_NOT_EXIST);
        }
    }
    /**
     * 非工作日异常
     */
    public static class NotWorkdayException extends BusinessException {
        public NotWorkdayException() {
            super(ErrorCode.NOT_WORKDAY);
        }
    }
    /**
     * 日历创建失败异常
     */
    public static class CalendarCreateError extends BusinessException {
        public CalendarCreateError(String msg) {
            super(ErrorCode.CALENDAR_CREATE_ERROR,msg);
        }
    }
}
