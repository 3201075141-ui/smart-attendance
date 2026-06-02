package com.qingyi.smartattendance.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("attendance_rules")
public class AttendanceRules {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ruleName;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private Integer toleranceMinutes;
    private Integer status;
    private Long createdBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
