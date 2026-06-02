package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class LeavePageDTO {
    private Integer pageNum;
    private Integer pageSize;

    private String leaveType;
    private String status;
    private String department;
}
