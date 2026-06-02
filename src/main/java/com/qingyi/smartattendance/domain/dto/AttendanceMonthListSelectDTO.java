package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class AttendanceMonthListSelectDTO {
    private int month;
    private String status;
    private String realName;
    private String department;
}
