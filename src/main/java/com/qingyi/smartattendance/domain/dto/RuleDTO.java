package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

import java.time.LocalTime;

@Data
public class RuleDTO {
    private Long id;
    private String ruleName;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private Integer toleranceMinutes;
}
