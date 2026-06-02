package com.qingyi.smartattendance.common.exception;

public class LeaveException extends RuntimeException{
    private LeaveException() {}
    /**
     * 重复请假异常
     */
    public static class PendingExistException extends BusinessException {
        public PendingExistException() {
            super(ErrorCode.PENDING_EXIST);
        }
    }
    /**
     * 请假不存在异常
     */
    public static class LeaveNotExistException extends BusinessException {
        public LeaveNotExistException() {
            super(ErrorCode.LEAVE_NOT_EXIST);
        }
        public LeaveNotExistException(String msg) {
            super(ErrorCode.LEAVE_NOT_EXIST, msg);
        }
        public LeaveNotExistException(Long id) {
            super(ErrorCode.LEAVE_NOT_EXIST, "申请不存在：" + id);
        }
    }
    /**
     * 请假状态异常
     */
    public static class LeaveStatusErrorException extends BusinessException {
        public LeaveStatusErrorException() {
            super(ErrorCode.LEAVE_STATUS_ERROR);
        }
    }
    /**
     * 请假日期不是工作日异常
     */
    public static class LeaveDateNotWorkdayException extends BusinessException {
        public LeaveDateNotWorkdayException() {
            super(ErrorCode.LEAVE_DATE_NOT_WORKDAY);
        }
    }
    /**
     * 请假日期已经过去异常
     */
    public static class LeaveDatePastException extends BusinessException {
        public LeaveDatePastException() {
            super(ErrorCode.LEAVE_DATE_PAST);
        }
    }
}
