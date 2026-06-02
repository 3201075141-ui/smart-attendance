package com.qingyi.smartattendance.common.exception;

public class RuleException extends RuntimeException{
    /**
     * 规则不存在异常
     */
    public static class RuleNotExistException extends BusinessException {
        public RuleNotExistException() {
            super(ErrorCode.RULE_NOT_EXIST);
        }
        public RuleNotExistException(Long id) {
            super(ErrorCode.RULE_NOT_EXIST, String.valueOf(id));
        }
    }
    /**
     * 规则状态异常
     */
    public static class RuleStatusException extends BusinessException {
        public RuleStatusException() {
            super(ErrorCode.RULE_STATUS_ERROR);
        }
    }
}
