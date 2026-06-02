package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class UserUpdateDTO {
    private Long id;
    private String username;
    private String realName;
    private String email;
    private String phone;

    private String department;
    private String position;
    private String role;
    private Long directLeaderId;
    private String status;
}
