package com.qingyi.smartattendance.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("calendar_data")
public class CalendarData {
    @TableId(type = IdType.AUTO)
    private Long id;
    private LocalDate date;
    private Integer isWorkday;
    private Integer isManual;
    private String remark;
    private Long manualBy;
    private LocalDateTime updateTime;
}
