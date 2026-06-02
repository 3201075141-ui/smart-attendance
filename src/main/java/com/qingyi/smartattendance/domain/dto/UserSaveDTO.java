package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class UserSaveDTO {
    private String username;
    private String realName;
    private String email;
    private String phone;
    private String status;
    private String department;
    private String position;
}
