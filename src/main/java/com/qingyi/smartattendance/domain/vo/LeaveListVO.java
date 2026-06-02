package com.qingyi.smartattendance.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LeaveListVO {
    private Long id;
    private String realName;
    private String department;
    private String leaveType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String reason;
    private String status;
}
