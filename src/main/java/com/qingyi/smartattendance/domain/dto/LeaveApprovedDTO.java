package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class LeaveApprovedDTO {
    private Long id;
    private String approvalComment;
    private String status;
}
