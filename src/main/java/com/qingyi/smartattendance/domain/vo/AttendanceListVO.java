package com.qingyi.smartattendance.domain.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AttendanceListVO {
    private Long id;
    private Long userId;
    private String realName;
    private LocalDate recordDate;
    private String department;
    private String status;
}
