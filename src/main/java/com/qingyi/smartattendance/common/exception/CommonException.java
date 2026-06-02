package com.qingyi.smartattendance.common.exception;


public class CommonException extends RuntimeException{
    private CommonException() {}
    /**
     * 系统异常
     */
    public static class SystemException extends BusinessException {
        public SystemException(String msg) {
            super(ErrorCode.SYSTEM_ERROR,"系统异常：" + msg);
        }
    }
    /**
     * 参数为空异常
     */
    public static class ParamIsEmptyException extends BusinessException {
        public ParamIsEmptyException() {
            super(ErrorCode.PARAM_IS_EMPTY);
        }
        public ParamIsEmptyException(String param) {
            super(ErrorCode.PARAM_IS_EMPTY, "参数" + param + "为空");
        }
    }
    /**
     * 参数异常
     */
    public static class ParamErrorException extends BusinessException {
        public ParamErrorException(String param) {
            super(ErrorCode.PARAM_ERROR, "参数" + param + "异常");
        }
    }
    /**
     * 系统繁忙
     */
    public static class SystemBusy extends BusinessException {
        public SystemBusy() {
            super(ErrorCode.SYSTEM_BUSY);
        }
    }
}
