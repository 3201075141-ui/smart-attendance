package com.qingyi.smartattendance.domain.dto;

import lombok.Data;

@Data
public class ForgetPasswordDTO {
    private String username;
    private String newPassword;
    private String confirmPassword;
    private String phone;
}
