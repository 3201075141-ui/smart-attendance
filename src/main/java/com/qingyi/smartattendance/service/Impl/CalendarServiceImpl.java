package com.qingyi.smartattendance.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.qingyi.smartattendance.domain.dto.CalendarUpdateDTO;
import com.qingyi.smartattendance.domain.dto.HolidayApiResponse;
import com.qingyi.smartattendance.domain.dto.HolidayData;
import com.qingyi.smartattendance.domain.po.CalendarData;
import com.qingyi.smartattendance.domain.vo.CalendarVO;
import com.qingyi.smartattendance.common.exception.CalendarException;
import com.qingyi.smartattendance.mapper.CalendarDataMapper;
import com.qingyi.smartattendance.service.ICalendarService;
import com.qingyi.smartattendance.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CalendarServiceImpl extends ServiceImpl<CalendarDataMapper, CalendarData> implements ICalendarService {

    private final CalendarDataMapper calendarDataMapper;
    private final HolidayApiService holidayApiService;

    @Value("${calendar.keep-years:1}")
    private int keepYears;

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 同步指定年份的完整日历数据（包括所有日期）
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean syncYearCalendar(int year) {
        try {
            log.info("开始生成{}年完整日历数据...", year);

            // 1. 从API获取节假日和调休数据
            Map<LocalDate, HolidayData> holidayDataMap = fetchHolidayDataFromApi(year);

            // 2. 获取现有数据
            Map<LocalDate, CalendarData> existingDataMap = getExistingDataForYear(year);

            int insertCount = 0;
            int updateCount = 0;
            int skipCount = 0;
            int errorCount = 0;

            // 3. 生成全年数据（从1月1日到12月31日）
            LocalDate startDate = LocalDate.of(year, 1, 1);
            LocalDate endDate = LocalDate.of(year, 12, 31);

            for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
                try {
                    HolidayData holidayData = holidayDataMap.get(date);
                    CalendarData existingData = existingDataMap.get(date);

                    // 如果是手动调整的数据，跳过
                    if (existingData != null && existingData.getIsManual() == 1) {
                        skipCount++;
                        continue;
                    }

                    // 生成当天的日历数据
                    CalendarData calendarData = createCalendarDataForDate(date, holidayData);

                    if (existingData != null) {
                        // 检查是否需要更新
                        if (needUpdate(existingData, calendarData)) {
                            calendarData.setId(existingData.getId());
                            calendarData.setUpdateTime(LocalDateTime.now());
                            calendarDataMapper.updateById(calendarData);
                            updateCount++;
                        } else {
                            skipCount++;
                        }
                    } else {
                        // 新增数据
                        calendarData.setUpdateTime(LocalDateTime.now());
                        calendarDataMapper.insert(calendarData);
                        insertCount++;
                    }
                } catch (Exception e) {
                    log.error("处理日期{}数据失败: {}", date, e.getMessage());
                    errorCount++;
                }
            }

            log.info("{}年日历数据生成完成，新增:{}条，更新:{}条，跳过:{}条，失败:{}条",
                    year, insertCount, updateCount, skipCount, errorCount);

            // 清理过期数据
            cleanupOldData();

            // 只要没有错误，就算成功
            return errorCount == 0;
        } catch (Exception e) {
            log.error("生成{}年日历数据失败: {}", year, e.getMessage(), e);
            return false;
        }
    }

    /**
     * 从API获取节假日数据
     */
    private Map<LocalDate, HolidayData> fetchHolidayDataFromApi(int year) {
        Map<LocalDate, HolidayData> holidayDataMap = new HashMap<>();

        try {
            HolidayApiResponse apiResponse = holidayApiService.getYearHolidays(year);

            if (apiResponse.getData() != null && apiResponse.getData().length > 0) {
                for (HolidayData holidayData : apiResponse.getData()) {
                    LocalDate date = LocalDate.parse(holidayData.getDate(), dateFormatter);
                    holidayDataMap.put(date, holidayData);
                }
                log.info("成功获取{}年节假日数据，共{}条记录", year, apiResponse.getData().length);
            } else {
                log.warn("{}年没有获取到节假日数据", year);
            }
        } catch (Exception e) {
            throw new CalendarException.CalendarCreateError(e.getMessage());
        }

        return holidayDataMap;
    }

    /**
     * 为指定日期创建日历数据
     */
    private CalendarData createCalendarDataForDate(LocalDate date, HolidayData holidayData) {
        CalendarData calendarData = new CalendarData();
        calendarData.setDate(date);

        int isWorkday;
        String remark;

        if (holidayData != null) {
            // 有节假日或调休数据
            int dayType = holidayData.getDayType();
            String holidayName = holidayData.getHoliday();

            switch (dayType) {
                case 0: // 工作日（普通工作日）
                    isWorkday = 1;
                    remark = holidayName != null && !holidayName.isEmpty() ? holidayName : "工作日";
                    break;
                case 1: // 节假日
                case 2: // 周末
                    isWorkday = 0;
                    remark = holidayName != null && !holidayName.isEmpty() ? holidayName : "休息日";
                    break;
                case 3: // 调休工作日
                    isWorkday = 1;
                    remark = holidayName != null && !holidayName.isEmpty() ?
                            "调休(" + holidayName + ")" : "调休工作日";
                    break;
                default:
                    // 默认按周末判断
                    isWorkday = (date.getDayOfWeek().getValue() < 6) ? 1 : 0;
                    remark = isWorkday == 1 ? "工作日" : "周末";
            }
        } else {
            // 没有节假日数据，按正常规则判断
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            if (dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY) {
                isWorkday = 0;
                remark = "周末";
            } else {
                isWorkday = 1;
                remark = "工作日";
            }
        }

        calendarData.setIsWorkday(isWorkday);
        calendarData.setRemark(remark);
        calendarData.setIsManual(0); // 自动生成

        return calendarData;
    }

    /**
     * 获取指定年份的现有数据
     */
    private Map<LocalDate, CalendarData> getExistingDataForYear(int year) {
        List<CalendarData> existingList = calendarDataMapper.selectList(
                new QueryWrapper<CalendarData>()
                        .apply("YEAR(date) = {0}", year)
        );

        Map<LocalDate, CalendarData> result = new HashMap<>();
        for (CalendarData data : existingList) {
            result.put(data.getDate(), data);
        }
        return result;
    }

    /**
     * 检查是否需要更新
     */
    private boolean needUpdate(CalendarData existing, CalendarData newData) {
        return !Objects.equals(existing.getIsWorkday(), newData.getIsWorkday()) ||
                !Objects.equals(existing.getRemark(), newData.getRemark());
    }

    /**
     * 清理过期数据（保留最近几年）
     */
    @Transactional(rollbackFor = Exception.class)
    public void cleanupOldData() {
        int currentYear = LocalDate.now().getYear();
        int deleteBeforeYear = currentYear - keepYears;

        if (deleteBeforeYear > 0) {
            int deleted = calendarDataMapper.delete(
                    new QueryWrapper<CalendarData>()
                            .apply("YEAR(date) < {0}", deleteBeforeYear)
            );
            log.info("清理过期数据，删除{}年之前的数据，共{}条", deleteBeforeYear, deleted);
        }
    }

    /**
     * 初始化日历数据
     */
    @Transactional
    public boolean initCalendarData() {
        try {
            int currentYear = LocalDate.now().getYear();

            // 只生成当前年份完整数据
            boolean success = syncWithRetry(currentYear,5);

            if (success) {
                log.info("初始化日历数据成功，已生成{}年完整数据", currentYear);
            } else {
                log.warn("初始化日历数据失败或{}年无数据生成", currentYear);
            }

            return success;
        } catch (Exception e) {
            log.error("初始化日历数据失败: {}", e.getMessage(), e);
            return false;
        }
    }

    public boolean syncWithRetry(int year, int maxRetries) {
        for (int i = 1; i <= maxRetries; i++) {
            try {
                log.info("尝试同步{}年数据，第{}/{}次", year, i, maxRetries);
                boolean success = syncYearCalendar(year);

                if (success) {
                    return true;
                }
                // 同步失败但没有抛异常（可能是API返回空数据）
                log.warn("第{}次同步返回失败，{}秒后重试", i, i * 5);

            } catch (Exception e) {
                log.error("第{}次同步异常: {}", i, e.getMessage());
            }

            // 最后一次重试失败后不再等待
            if (i < maxRetries) {
                try {
                    Thread.sleep(5000L * i);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    log.error("重试被中断");
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * 判断指定日期是否为工作日
     */
    @Override
    public boolean isWorkday(LocalDate date) {
        CalendarData calendarData = calendarDataMapper.selectOne(
                new QueryWrapper<CalendarData>()
                        .eq("date", date)
        );
        if (calendarData == null) {
            throw new CalendarException.CalendarNotExistException();
        }
        return calendarData.getIsWorkday() == 1;
    }

    // 获取日历列表
    @Override
    public List<CalendarVO> getCalendarList(int month) {
        int year = LocalDate.now().getYear();
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.atEndOfMonth();
        LambdaQueryWrapper<CalendarData> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.between(CalendarData::getDate, startDate, endDate);
        List<CalendarData> calendarDataList = calendarDataMapper.selectList(queryWrapper);
        List<CalendarVO> volist = new ArrayList<>();
        for (CalendarData calendarData : calendarDataList) {
            CalendarVO vo = new CalendarVO();
            vo.setId(calendarData.getId());
            vo.setDate(calendarData.getDate());
            vo.setIsWorkday(calendarData.getIsWorkday());
            volist.add(vo);
        }
        return volist;
    }

    // 更新日历
    @Override
    public void updateCalendar(CalendarUpdateDTO dto) {
        LambdaQueryWrapper<CalendarData> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(CalendarData::getId, dto.getId());
        CalendarData calendar = getOne(queryWrapper);
        if (calendar == null) {
            throw new CalendarException.CalendarNotExistException();
        }
        LambdaUpdateWrapper<CalendarData> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(CalendarData::getId, dto.getId())
                .set(CalendarData::getIsManual,1)
                .set(CalendarData::getRemark,dto.getRemark())
                .set(CalendarData::getManualBy, SecurityUtil.getCurrentUserId())
                .set(CalendarData::getUpdateTime, LocalDateTime.now());
        if (calendar.getIsWorkday() == 0) {
            updateWrapper.set(CalendarData::getIsWorkday, 1);
        } else {
            updateWrapper.set(CalendarData::getIsWorkday, 0);
        }
        update(updateWrapper);
    }
}