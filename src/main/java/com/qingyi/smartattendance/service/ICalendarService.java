package com.qingyi.smartattendance.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.qingyi.smartattendance.domain.dto.CalendarUpdateDTO;
import com.qingyi.smartattendance.domain.po.CalendarData;
import com.qingyi.smartattendance.domain.vo.CalendarVO;

import java.time.LocalDate;
import java.util.List;

public interface ICalendarService extends IService<CalendarData> {
    List<CalendarVO> getCalendarList(int month);

    void updateCalendar(CalendarUpdateDTO dto);
    boolean isWorkday(LocalDate date);
}
