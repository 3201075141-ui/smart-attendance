package com.qingyi.smartattendance.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    SYSTEM_ERROR(500, "系统异常"),
    PARAM_IS_EMPTY(1001, "参数为空"),
    PARAM_ERROR(1002, "参数错误"),
    SYSTEM_BUSY(1003, "系统繁忙"),
    USER_NOT_EXIST(2001, "用户不存在"),
    PASSWORD_ERROR(2002, "密码错误"),
    PASSWORD_UPDATE_ERROR(2003, "密码修改失败"),
    PASSWORD_PROTECTION_VERIFICATION_FAILED(2004, "密码验证失败"),
    USER_IS_EXIST(2005, "用户已存在"),
    USER_STATUS_ERROR(2006, "用户状态异常"),
    NOT_CURRENT_USER(2007, "非当前用户"),
    NON_CURRENT_USER_LEADER(2008, "非当前用户上级"),
    ROLE_ERROR(2009, "权限异常"),
    USER_IS_LEAVE(2010, "用户已请假"),
    NO_SUBORDINATES(2011, "无下级"),
    RULE_NOT_EXIST(3001, "考勤规则不存在"),
    RULE_STATUS_ERROR(3002, "考勤规则状态异常"),
    REPEAT_ATTENDANCE(3003, "重复打卡"),
    NOT_CLOCK_TIME(3004, "非打卡时间"),
    RECORD_NOT_EXIST(3005, "考勤记录不存在"),
    LEAVE_NOT_EXIST(5001, "请假记录不存在"),
    PENDING_EXIST(5002, "已存在未结束的请假申请"),
    LEAVE_STATUS_ERROR(5003, "请假状态异常"),
    LEAVE_DATE_NOT_WORKDAY(5004, "请假日期非工作日"),
    LEAVE_DATE_PAST(5005, "请假日期已过"),
    CALENDAR_NOT_EXIST(6001, "日历数据不存在"),
    CALENDAR_CREATE_ERROR(6002, "日历创建失败"),
    NOT_WORKDAY(6002, "非工作日"),

    TEST(100000, "测试异常");

    private final Integer code;
    private final String message;
}
