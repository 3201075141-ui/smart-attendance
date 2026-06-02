package com.qingyi.smartattendance.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("attendance_records")
public class AttendanceRecords {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private LocalDate recordDate;
    private LocalTime clockInTime;
    private LocalTime clockOutTime;
    private String department;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
