package com.qingyi.smartattendance.common.exception;

public class AttendanceException extends RuntimeException{
    private AttendanceException() {}

    /**
     * 重复打卡异常
     */
    public static class RepeatAttendanceException extends BusinessException {
        public RepeatAttendanceException(String  type) {
            super(ErrorCode.REPEAT_ATTENDANCE, "重复打卡：" + type);
        }
    }
    /**
     * 非打卡时间异常
     */
    public static class NotClockTimeException extends BusinessException {
        public NotClockTimeException(String  type) {
            super(ErrorCode.NOT_CLOCK_TIME, "非打卡时间：" + type);
        }
    }
    /**
     * 考勤记录不存在异常
     */
    public static class RecordNotExistException extends BusinessException {
        public RecordNotExistException() {
            super(ErrorCode.RECORD_NOT_EXIST);
        }
    }
}
