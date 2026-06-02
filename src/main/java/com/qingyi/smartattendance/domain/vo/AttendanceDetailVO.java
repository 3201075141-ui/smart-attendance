package com.qingyi.smartattendance.domain.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AttendanceDetailVO {
    private Long id;
    private Long userId;
    private String realName;
    private LocalDate recordDate;
    private LocalTime clockInTime;
    private LocalTime clockOutTime;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private String department;
    private String status;
}
