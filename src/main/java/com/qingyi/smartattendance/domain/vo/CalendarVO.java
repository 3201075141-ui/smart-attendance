package com.qingyi.smartattendance.domain.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class CalendarVO {
    private Long id;
    private LocalDate date;
    private Integer isWorkday;
}
