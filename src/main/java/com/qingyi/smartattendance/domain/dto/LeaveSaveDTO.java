package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LeaveSaveDTO {
    private String leaveType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String reason;
}
