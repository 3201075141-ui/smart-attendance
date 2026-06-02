package com.qingyi.smartattendance.domain.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)  // 忽略未知字段
public class HolidayData {
    
    @JsonProperty("daytype")
    private Integer dayType; // 0工作日,1节假日,2周末,3调休
    
    @JsonProperty("holiday")
    private String holiday; // 节假日名称
    
    @JsonProperty("rest")
    private Integer rest; // 1休息,0不休息
    
    @JsonProperty("week_desc_cn")
    private String weekDescCn; // 星期几中文
    
    @JsonProperty("date")
    private String date; // 日期字符串 yyyy-MM-dd
    
    @JsonProperty("week_desc_en")
    private String weekDescEn; // 星期几英文
    
    // 新增字段
    @JsonProperty("week")
    private Integer week; // 星期几的数字表示（0-6，0=周日）
}