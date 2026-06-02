package com.qingyi.smartattendance.controller.api;

import com.qingyi.smartattendance.domain.dto.CalendarUpdateDTO;
import com.qingyi.smartattendance.domain.result.Result;
import com.qingyi.smartattendance.domain.vo.CalendarVO;
import com.qingyi.smartattendance.service.ICalendarService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/calendar")
@Api(tags = "日历管理")
@RequiredArgsConstructor
public class CalendarController {

    private final ICalendarService calendarService;


    @GetMapping(value = {"/emp", "/emp/{month}"})
    @ApiOperation("获取日历")
    public Result<List<CalendarVO>> getCalendarList(@PathVariable(required = false) Integer month) {
        if (month == null) {
            month = LocalDate.now().getMonthValue();
        }
        log.info("获取日历:{}", month);
        return Result.success(calendarService.getCalendarList(month));
    }

    @PutMapping("/hr")
    @ApiOperation("更新日历")
    public Result<String> updateCalendar(@RequestBody CalendarUpdateDTO dto) {
        log.info("更新日历:{}",dto);
        calendarService.updateCalendar(dto);
        return Result.success("更新成功");
    }
}
