package com.qingyi.smartattendance.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.qingyi.smartattendance.domain.dto.AttendanceDayListSelectDTO;
import com.qingyi.smartattendance.domain.dto.AttendanceMonthListSelectDTO;
import com.qingyi.smartattendance.domain.po.AttendanceRecords;
import com.qingyi.smartattendance.domain.vo.AttendanceDetailVO;
import com.qingyi.smartattendance.domain.vo.AttendanceListVO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IAttendanceService extends IService<AttendanceRecords> {
    String clockIn(LocalDateTime clockInTime);

    String clockOut(LocalDateTime clockOutTime);

    AttendanceDetailVO empGetDetailAttendanceRecords(LocalDate day);

    List<AttendanceListVO> empGetMonthlyAttendanceRecords(int month);

    AttendanceDetailVO leaderGetDetailAttendanceRecords(Long id);

    List<AttendanceListVO> leaderGetDayAttendanceRecords(AttendanceDayListSelectDTO dto);

    List<AttendanceListVO> leaderGetMonthlyAttendanceRecords(AttendanceMonthListSelectDTO dto);

    AttendanceDetailVO hrGetDetailAttendanceRecords(Long id);

    List<AttendanceListVO> hrGetDayAttendanceRecords(AttendanceDayListSelectDTO dto);

    List<AttendanceListVO> hrGetMonthlyAttendanceRecords(AttendanceMonthListSelectDTO dto);
}
