package com.qingyi.smartattendance.controller.api;

import com.qingyi.smartattendance.domain.dto.AttendanceDayListSelectDTO;
import com.qingyi.smartattendance.domain.dto.AttendanceMonthListSelectDTO;
import com.qingyi.smartattendance.domain.result.Result;
import com.qingyi.smartattendance.domain.vo.AttendanceDetailVO;
import com.qingyi.smartattendance.domain.vo.AttendanceListVO;
import com.qingyi.smartattendance.service.IAttendanceService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/attendance")
@Api(tags = "考勤管理")
@RequiredArgsConstructor
public class AttendanceController {

    private final IAttendanceService attendanceService;

    @PostMapping("/emp/clock_in")
    @ApiOperation("员工上班打卡")
    public Result<String> clockIn(
            @RequestParam
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime clockInTime) {
        log.info("员工上班打卡:{}", clockInTime);
        String status = attendanceService.clockIn(clockInTime);
        return Result.success("打卡成功:" + status);
    }

    @PostMapping("/emp/clock_out")
    @ApiOperation("员工下班打卡")
    public Result<String> clockOut(
            @RequestParam
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime clockOutTime) {
        log.info("员工下班打卡:{}", clockOutTime);
        String status = attendanceService.clockOut(clockOutTime);
        return Result.success("打卡成功:" + status);
    }

    @GetMapping("/emp/detail")
    @ApiOperation("查询员工打卡详情")
    public Result<AttendanceDetailVO> empGetDetailAttendanceRecords(@RequestParam
                                                                      @DateTimeFormat(pattern = "yyyy-MM-dd")
                                                                      LocalDate day) {
        log.info("查询员工打卡详情:{}", day);
        return Result.success(attendanceService.empGetDetailAttendanceRecords(day));
    }

    @GetMapping("/emp/monthly/{month}")
    @ApiOperation("查询员工月度考勤")
    public Result<List<AttendanceListVO>> empGetMonthlyAttendanceRecords(@PathVariable int month) {
        log.info("查询员工月度考勤:{}", month);
        return Result.success(attendanceService.empGetMonthlyAttendanceRecords(month));
    }

    @PostMapping("/leader/detail")
    @ApiOperation("查询部门考勤详情")
    public Result<AttendanceDetailVO> leaderGetDetailAttendanceRecords(Long id) {
        log.info("查询部门考勤详情:{}", id);
        return Result.success(attendanceService.leaderGetDetailAttendanceRecords(id));
    }

    @PostMapping("/leader/day")
    @ApiOperation("查询部门某日考勤")
    public Result<List<AttendanceListVO>> leaderGetDayAttendanceRecords(@RequestBody AttendanceDayListSelectDTO dto) {
        log.info("查询部门某日考勤:{}", dto);
        return Result.success(attendanceService.leaderGetDayAttendanceRecords(dto));
    }

    @PostMapping("/leader/monthly")
    @ApiOperation("查询部门月度考勤")
    public Result<List<AttendanceListVO>> leaderGetMonthlyAttendanceRecords(@RequestBody AttendanceMonthListSelectDTO dto) {
        log.info("查询部门月度考勤:{}", dto);
        return Result.success(attendanceService.leaderGetMonthlyAttendanceRecords(dto));
    }

    @PostMapping("/hr/detail")
    @ApiOperation("查询考勤详情")
    public Result<AttendanceDetailVO> hrGetDetailAttendanceRecords(Long id) {
        log.info("查询考勤详情:{}", id);
        return Result.success(attendanceService.hrGetDetailAttendanceRecords(id));
    }

    @PostMapping("/hr/day")
    @ApiOperation("查询某日考勤")
    public Result<List<AttendanceListVO>> hrGetDayAttendanceRecords(@RequestBody AttendanceDayListSelectDTO dto) {
        log.info("查询某日考勤:{}", dto);
        return Result.success(attendanceService.hrGetDayAttendanceRecords(dto));
    }

    @PostMapping("/hr/monthly")
    @ApiOperation("查询月度考勤")
    public Result<List<AttendanceListVO>> hrGetMonthlyAttendanceRecords(@RequestBody AttendanceMonthListSelectDTO dto) {
        log.info("查询月度考勤:{}", dto);
        return Result.success(attendanceService.hrGetMonthlyAttendanceRecords(dto));
    }
}
