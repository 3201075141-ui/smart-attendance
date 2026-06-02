package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class UserPageDTO {
    private Integer pageNum;
    private Integer pageSize;

    private String realName;
    private String status;
    private String department;
    private String role;
}
