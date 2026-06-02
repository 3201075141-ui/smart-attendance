package com.qingyi.smartattendance.domain.vo;

import lombok.Data;

import java.time.LocalTime;

@Data
public class RuleVO {
    private Long id;
    private String ruleName;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private Integer toleranceMinutes;
    private Integer status;
    private Long createdBy;
}
