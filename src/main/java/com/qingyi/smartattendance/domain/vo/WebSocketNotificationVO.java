package com.qingyi.smartattendance.domain.vo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class WebSocketNotificationVO {
    private String type;
    private String title;
    private String content;
    private Long dataId;
    private String dataType;
    private LocalDateTime time = LocalDateTime.now();
}