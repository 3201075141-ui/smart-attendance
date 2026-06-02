package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AttendanceDayListSelectDTO {
    private LocalDate day;
    private String status;
    private String realName;
    private String department;
}
