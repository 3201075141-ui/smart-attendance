package com.qingyi.smartattendance.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.qingyi.smartattendance.common.exception.*;
import com.qingyi.smartattendance.common.constants.AttendanceConstants;
import com.qingyi.smartattendance.common.constants.LeaveConstants;
import com.qingyi.smartattendance.common.constants.UserConstants;
import com.qingyi.smartattendance.domain.dto.AttendanceDayListSelectDTO;
import com.qingyi.smartattendance.domain.dto.AttendanceMonthListSelectDTO;
import com.qingyi.smartattendance.domain.po.AttendanceRecords;
import com.qingyi.smartattendance.domain.po.LeaveApplications;
import com.qingyi.smartattendance.domain.po.Users;
import com.qingyi.smartattendance.domain.vo.AttendanceDetailVO;
import com.qingyi.smartattendance.domain.vo.AttendanceListVO;
import com.qingyi.smartattendance.domain.vo.RuleVO;
import com.qingyi.smartattendance.mapper.AttendanceMapper;
import com.qingyi.smartattendance.service.*;
import com.qingyi.smartattendance.utils.MyBeanUtil;
import com.qingyi.smartattendance.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl extends ServiceImpl<AttendanceMapper, AttendanceRecords> implements IAttendanceService {

    private final AttendanceMapper attendanceMapper;
    private final IUserService userService;
    private final ICalendarService calendarService;
    private final IRuleService ruleService;
    private final ILeaveService leaveService;

    @Value("${attendance.clock-window:30}")
    private Long clockWindow;

    //打上班卡
    @Override
    @Transactional
    public String clockIn(LocalDateTime clockInTime) {
        //判断是否工作日
        if (!calendarService.isWorkday(clockInTime.toLocalDate())) {
            throw new CalendarException.NotWorkdayException();
        }
        //判断用户状态
        Users user = userService.getById(SecurityUtil.getCurrentUserId());
        if (user.getStatus().equals(UserConstants.LEAVE) || user.getStatus().equals(UserConstants.INACTIVE)) {
            throw new UserException.UserStatusException(user.getStatus());
        }
        //判断用户今天是否已打卡
        LambdaQueryWrapper<AttendanceRecords> attendanceWrapper = new LambdaQueryWrapper<>();
        attendanceWrapper.eq(AttendanceRecords::getUserId, user.getId())
                .eq(AttendanceRecords::getRecordDate, clockInTime.toLocalDate());
        AttendanceRecords record = getOne(attendanceWrapper);
        if (record != null) {
            throw new AttendanceException.RepeatAttendanceException("上班");
        }
        //获取当前规则
        RuleVO rule = ruleService.getActiveRule();

        LocalDateTime clockInStartTime;
        LocalDateTime clockInEndTime;
        //处理复工状态
        if (user.getStatus().equals(UserConstants.WORK_RESUMED)) {
            LambdaQueryWrapper<LeaveApplications> leaveWrapper = new LambdaQueryWrapper<>();
            leaveWrapper.eq(LeaveApplications::getUserId, user.getId())
                    .eq(LeaveApplications::getStatus, LeaveConstants.COMPLETE)
                    .between(LeaveApplications::getEndTime, clockInTime.toLocalDate().atStartOfDay(), clockInTime.toLocalDate().atTime(23, 59, 59))
                    .orderByDesc(LeaveApplications::getEndTime)  // 按结束时间倒序
                    .last("LIMIT 1");  // 只取一条
            LeaveApplications leave = leaveService.getOne(leaveWrapper);
            if (leave == null) {
                throw new LeaveException.LeaveNotExistException("您没有结束的请假申请");
            }
            clockInStartTime = leave.getEndTime();
            clockInEndTime = leave.getEndTime().plusMinutes(clockWindow);
            if (clockInTime.isBefore(clockInStartTime) || clockInTime.isAfter(clockInEndTime)) {
                throw new AttendanceException.NotClockTimeException("上班");
            }
            //新增打卡记录
            record = new AttendanceRecords();
            record.setUserId(user.getId());
            record.setRecordDate(clockInTime.toLocalDate());
            record.setClockInTime(clockInTime.toLocalTime());
            record.setDepartment(user.getDepartment());

            //判断打卡状态
            if (clockInTime.isAfter(leave.getEndTime().plusMinutes(rule.getToleranceMinutes()))) {
                record.setStatus(AttendanceConstants.LATE);
            } else {
                record.setStatus(AttendanceConstants.NORMAL);
            }

            record.setCreateTime(clockInTime);
            record.setUpdateTime(clockInTime);
            save(record);

            //更新用户状态
            userService.setStatusActive(user.getId());

            //返回打卡状态
            return record.getStatus();
        } else {
            //处理正常打卡状态
            //判断当前时间是不是打卡时间
            clockInStartTime = rule.getWorkStartTime().atDate(clockInTime.toLocalDate()).minusMinutes(clockWindow);
            clockInEndTime = rule.getWorkStartTime().atDate(clockInTime.toLocalDate()).plusMinutes(clockWindow);
            if (clockInTime.isBefore(clockInStartTime) || clockInTime.isAfter(clockInEndTime)) {
                throw new AttendanceException.NotClockTimeException("上班");
            }

            //新增打卡记录
            record = new AttendanceRecords();
            record.setUserId(user.getId());
            record.setRecordDate(clockInTime.toLocalDate());
            record.setClockInTime(clockInTime.toLocalTime());
            record.setDepartment(user.getDepartment());

            //判断打卡状态
            if (clockInTime.isAfter(rule.getWorkStartTime().atDate(clockInTime.toLocalDate()).plusMinutes(rule.getToleranceMinutes()))) {
                record.setStatus(AttendanceConstants.LATE);
            } else {
                record.setStatus(AttendanceConstants.NORMAL);
            }

            record.setCreateTime(clockInTime);
            record.setUpdateTime(clockInTime);
            save(record);

            //返回打卡状态
            return record.getStatus();
        }
    }

    //下班打卡
    @Override
    @Transactional
    public String clockOut(LocalDateTime clockOutTime) {
        Users user = userService.getById(SecurityUtil.getCurrentUserId());
        RuleVO rule = ruleService.getActiveRule();

        LocalDateTime clockOutStartTime = rule.getWorkEndTime().atDate(clockOutTime.toLocalDate()).minusMinutes(clockWindow);
        LocalDateTime clockOutEndTime = rule.getWorkEndTime().atDate(clockOutTime.toLocalDate()).plusMinutes(clockWindow);
        String status;

        //判断用户今天是否已打卡
        LambdaQueryWrapper<AttendanceRecords> attendanceWrapper = new LambdaQueryWrapper<>();
        attendanceWrapper.eq(AttendanceRecords::getUserId, user.getId())
                .eq(AttendanceRecords::getRecordDate, clockOutTime.toLocalDate());
        AttendanceRecords record = getOne(attendanceWrapper);
        //判断打卡时间
        if (clockOutTime.isBefore(clockOutStartTime) || clockOutTime.isAfter(clockOutEndTime)) {
            throw new AttendanceException.NotClockTimeException("下班");
        }
        //处理正常情况（有打上班卡）
        if (record != null) {
            //如果有打卡记录，就不需要判断今天是不是工作日、员工状态了，直接处理打卡
            if (record.getClockOutTime() != null) {
                throw new AttendanceException.RepeatAttendanceException("下班");
            }
            if (record.getStatus().equals(AttendanceConstants.NORMAL)) {
                if (clockOutTime.isBefore(rule.getWorkEndTime().atDate(clockOutTime.toLocalDate()).minusMinutes(rule.getToleranceMinutes()))) {
                    status = AttendanceConstants.EARLY;
                    record.setStatus(AttendanceConstants.EARLY);
                } else {
                    status = AttendanceConstants.NORMAL;
                    record.setStatus(AttendanceConstants.NORMAL);
                }
            } else if (record.getStatus().equals(AttendanceConstants.LATE)) {
                if (clockOutTime.isBefore(rule.getWorkEndTime().atDate(clockOutTime.toLocalDate()).minusMinutes(rule.getToleranceMinutes()))) {
                    status = AttendanceConstants.EARLY;
                    record.setStatus(AttendanceConstants.LATE_AND_EARLY);
                } else {
                    status = AttendanceConstants.NORMAL;
                    record.setStatus(AttendanceConstants.LATE);
                }
            } else {
                throw new CommonException.SystemException("打卡异常，请联系管理员");
            }
            record.setClockOutTime(clockOutTime.toLocalTime());
            record.setUpdateTime(clockOutTime);
        } else {
            //处理漏打上班卡的情况
            //判断是否工作日
            if (!calendarService.isWorkday(clockOutTime.toLocalDate())) {
                throw new CalendarException.NotWorkdayException();
            }
            //判断用户状态
            if (!user.getStatus().equals(UserConstants.ACTIVE) && !user.getStatus().equals(UserConstants.WORK_RESUMED)) {
                throw new UserException.UserStatusException(user.getStatus());
            }
            status = AttendanceConstants.NOT_CLOCK_IN;
            //处理复工且漏打上班卡
            if (user.getStatus().equals(UserConstants.WORK_RESUMED)) {
                LambdaQueryWrapper<LeaveApplications> leaveWrapper = new LambdaQueryWrapper<>();
                leaveWrapper.eq(LeaveApplications::getUserId, user.getId())
                        .eq(LeaveApplications::getStatus, LeaveConstants.COMPLETE)
                        .between(LeaveApplications::getEndTime, clockOutTime.toLocalDate().atStartOfDay(), clockOutTime.toLocalDate().atTime(23, 59, 59))
                        .orderByDesc(LeaveApplications::getEndTime)  // 按结束时间倒序
                        .last("LIMIT 1");  // 只取一条
                LeaveApplications leave = leaveService.getOne(leaveWrapper);
                if (leave == null) {
                    throw new LeaveException.LeaveNotExistException("您没有结束的请假申请");
                }
                if (clockOutTime.isBefore(clockOutStartTime) || clockOutTime.isAfter(clockOutEndTime)) {
                    throw new AttendanceException.NotClockTimeException("下班");
                }
                record = new AttendanceRecords();
                record.setUserId(user.getId());
                record.setRecordDate(clockOutTime.toLocalDate());
                record.setClockOutTime(clockOutTime.toLocalTime());
                record.setDepartment(user.getDepartment());
                record.setStatus(AttendanceConstants.NOT_CLOCK_IN);
                record.setCreateTime(clockOutTime);
                record.setUpdateTime(clockOutTime);

                //更新用户状态
                userService.setStatusActive(user.getId());

                //处理漏打卡状态
            } else {
                record = new AttendanceRecords();
                record.setUserId(user.getId());
                record.setRecordDate(clockOutTime.toLocalDate());
                record.setClockOutTime(clockOutTime.toLocalTime());
                record.setDepartment(user.getDepartment());
                record.setStatus(AttendanceConstants.NOT_CLOCK_IN);
                record.setCreateTime(clockOutTime);
                record.setUpdateTime(clockOutTime);
            }
        }
        saveOrUpdate(record);
        return status;
    }

    // 获取员工详情考勤记录
    @Override
    public AttendanceDetailVO empGetDetailAttendanceRecords(LocalDate day) {
        Users user = userService.getById(SecurityUtil.getCurrentUserId());
        AttendanceDetailVO vo = new AttendanceDetailVO();
        vo.setUserId(SecurityUtil.getCurrentUserId());
        vo.setRealName(user.getRealName());

        RuleVO rule = ruleService.getActiveRule();

        LambdaQueryWrapper<AttendanceRecords> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AttendanceRecords::getUserId, SecurityUtil.getCurrentUserId())
                .eq(AttendanceRecords::getRecordDate, day);
        AttendanceRecords record = getOne(queryWrapper);
        if (record != null) {
            vo.setId(record.getId());
            vo.setRecordDate(record.getRecordDate());
            vo.setClockInTime(record.getClockInTime());
            vo.setClockOutTime(record.getClockOutTime());
            vo.setDepartment(record.getDepartment());
            vo.setStatus(record.getStatus());
        } else {
            throw new AttendanceException.RecordNotExistException();
        }
        vo.setWorkStartTime(rule.getWorkStartTime());
        vo.setWorkEndTime(rule.getWorkEndTime());
        return vo;
    }

    // 获取员工月度考勤记录
    @Override
    public List<AttendanceListVO> empGetMonthlyAttendanceRecords(int month) {
        Long userId = SecurityUtil.getCurrentUserId();
        String realName = SecurityUtil.getCurrentRealName();
        YearMonth yearMonth = YearMonth.of(LocalDate.now().getYear(), month);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();
        LambdaQueryWrapper<AttendanceRecords> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AttendanceRecords::getUserId, userId)
                .between(AttendanceRecords::getRecordDate, start, end)
                .orderByAsc(AttendanceRecords::getRecordDate);
        List<AttendanceRecords> records = list(queryWrapper);
        List<AttendanceListVO> vos = new ArrayList<>();
        for (AttendanceRecords record : records) {
            AttendanceListVO vo = new AttendanceListVO();
            MyBeanUtil.copyNonNullProperties(record, vo);
            vo.setRealName(realName);
            vos.add(vo);
        }
        return vos;
    }

    //获取部门考勤记录详情
    @Override
    public AttendanceDetailVO leaderGetDetailAttendanceRecords(Long id) {
        Users leader = userService.getById(SecurityUtil.getCurrentUserId());
        if (!leader.getStatus().equals(UserConstants.ACTIVE)) {
            throw new UserException.UserStatusException(leader.getStatus());
        }

        AttendanceRecords record = getById(id);
        if (record == null) {
            throw new AttendanceException.RecordNotExistException();
        }
        Users emp = userService.getById(record.getUserId());
        if (emp == null) {
            throw new UserException.UserNotExistException(record.getUserId());
        }
        if (emp.getDirectLeaderId() == null) {
            throw new UserException.RoleErrorException();
        }
        if (!emp.getDirectLeaderId().equals(leader.getId())) {
            throw new UserException.NotCurrentUserLeaderException();
        }

        AttendanceDetailVO vo = new AttendanceDetailVO();
        vo.setUserId(emp.getId());
        vo.setRealName(emp.getRealName());
        RuleVO rule = ruleService.getActiveRule();
        if (rule == null) {
            throw new RuleException.RuleNotExistException();
        }

        vo.setId(record.getId());
        vo.setRecordDate(record.getRecordDate());
        vo.setClockInTime(record.getClockInTime());
        vo.setClockOutTime(record.getClockOutTime());
        vo.setDepartment(record.getDepartment());
        vo.setStatus(record.getStatus());
        vo.setWorkStartTime(rule.getWorkStartTime());
        vo.setWorkEndTime(rule.getWorkEndTime());
        return vo;
    }

    //获取部门某日考勤记录
    @Override
    public List<AttendanceListVO> leaderGetDayAttendanceRecords(AttendanceDayListSelectDTO dto) {
        Users leader = userService.getById(SecurityUtil.getCurrentUserId());
        if (!leader.getStatus().equals(UserConstants.ACTIVE)) {
            throw new UserException.UserStatusException(leader.getStatus());
        }

        LambdaQueryWrapper<Users> usersWrapper = new LambdaQueryWrapper<>();
        usersWrapper.eq(Users::getDirectLeaderId, leader.getId())
                .ne(Users::getStatus, UserConstants.INACTIVE);
        if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
            usersWrapper.like(Users::getRealName, dto.getRealName());
        }
        List<Users> users = userService.list(usersWrapper);
        if (users.isEmpty()) {
            throw new UserException.NoSubordinatesException();
        }

        Map<Long,Users> usersMap = users.stream().collect(Collectors.toMap(Users::getId, user -> user));
        List<Long> userIds = users.stream().map(Users::getId).collect(Collectors.toList());

        if (dto.getDay() == null) {
            dto.setDay(LocalDate.now());
        }

        LambdaQueryWrapper<AttendanceRecords> attendanceWrapper = new LambdaQueryWrapper<>();
        attendanceWrapper.in(AttendanceRecords::getUserId, userIds)
                .eq(AttendanceRecords::getRecordDate, dto.getDay())
                .orderByAsc(AttendanceRecords::getRecordDate);
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            attendanceWrapper.eq(AttendanceRecords::getStatus, dto.getStatus());
        }
        List<AttendanceRecords> records = list(attendanceWrapper);
        List<AttendanceListVO> vos = new ArrayList<>();
        for (AttendanceRecords record : records) {
            AttendanceListVO vo = new AttendanceListVO();
            vo.setId(record.getId());
            vo.setUserId(record.getUserId());
            vo.setRealName(usersMap.get(record.getUserId()).getRealName());
            vo.setRecordDate(record.getRecordDate());
            vo.setDepartment(usersMap.get(record.getUserId()).getDepartment());
            vo.setStatus(record.getStatus());
            vos.add(vo);
        }
        return vos;
    }

    //获取部门的月度考勤
    @Override
    public List<AttendanceListVO> leaderGetMonthlyAttendanceRecords(AttendanceMonthListSelectDTO dto) {
        Users leader = userService.getById(SecurityUtil.getCurrentUserId());
        if (!leader.getStatus().equals(UserConstants.ACTIVE)) {
            throw new UserException.UserStatusException(leader.getStatus());
        }
        if (dto.getMonth() < 0 || dto.getMonth() > 12) {
            throw new CommonException.ParamErrorException("month");
        }

        YearMonth yearMonth = YearMonth.of(LocalDate.now().getYear(), dto.getMonth());
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        LambdaQueryWrapper<Users> usersWrapper = new LambdaQueryWrapper<>();
        usersWrapper.eq(Users::getDirectLeaderId, leader.getId())
                .ne(Users::getStatus, UserConstants.INACTIVE);
        if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
            usersWrapper.like(Users::getRealName, dto.getRealName());
        }
        List<Users> users = userService.list(usersWrapper);
        if (users.isEmpty()) {
            throw new UserException.NoSubordinatesException();
        }

        Map<Long,Users> usersMap = users.stream().collect(Collectors.toMap(Users::getId, user -> user));
        List<Long> userIds = users.stream().map(Users::getId).collect(Collectors.toList());

        LambdaQueryWrapper<AttendanceRecords> attendanceWrapper = new LambdaQueryWrapper<>();
        attendanceWrapper.in(AttendanceRecords::getUserId, userIds)
                .between(AttendanceRecords::getRecordDate, start, end)
                .orderByAsc(AttendanceRecords::getRecordDate);
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            attendanceWrapper.eq(AttendanceRecords::getStatus, dto.getStatus());
        }
        List<AttendanceRecords> records = list(attendanceWrapper);
        List<AttendanceListVO> vos = new ArrayList<>();
        for (AttendanceRecords record : records) {
            AttendanceListVO vo = new AttendanceListVO();
            vo.setId(record.getId());
            vo.setUserId(record.getUserId());
            vo.setRealName(usersMap.get(record.getUserId()).getRealName());
            vo.setRecordDate(record.getRecordDate());
            vo.setDepartment(usersMap.get(record.getUserId()).getDepartment());
            vo.setStatus(record.getStatus());
            vos.add(vo);
        }
        return vos;
    }

    //获取员工考勤详情
    @Override
    public AttendanceDetailVO hrGetDetailAttendanceRecords(Long id) {
        Users hr = userService.getById(SecurityUtil.getCurrentUserId());
        if (!hr.getStatus().equals(UserConstants.ACTIVE)) {
            throw new UserException.UserStatusException(hr.getStatus());
        }

        AttendanceRecords record = getById(id);
        if (record == null) {
            throw new AttendanceException.RecordNotExistException();
        }
        Users emp = userService.getById(record.getUserId());
        if (emp == null) {
            throw new UserException.UserNotExistException();
        }

        RuleVO rule = ruleService.getActiveRule();
        if (rule == null) {
            throw new RuleException.RuleNotExistException();
        }
        AttendanceDetailVO vo = new AttendanceDetailVO();
        vo.setUserId(emp.getId());
        vo.setRealName(emp.getRealName());
        vo.setId(record.getId());
        vo.setRecordDate(record.getRecordDate());
        vo.setClockInTime(record.getClockInTime());
        vo.setClockOutTime(record.getClockOutTime());
        vo.setWorkStartTime(rule.getWorkStartTime());
        vo.setWorkEndTime(rule.getWorkEndTime());
        vo.setDepartment(emp.getDepartment());
        vo.setStatus(record.getStatus());
        return vo;
    }

    //获取HR的日度考勤
    @Override
    public List<AttendanceListVO> hrGetDayAttendanceRecords(AttendanceDayListSelectDTO dto) {
        if (dto.getDay() == null) {
            dto.setDay(LocalDate.now());
        }
        Users hr = userService.getById(SecurityUtil.getCurrentUserId());
        if (!hr.getStatus().equals(UserConstants.ACTIVE)) {
            throw new UserException.UserStatusException(hr.getStatus());
        }

        LambdaQueryWrapper<Users> usersWrapper = new LambdaQueryWrapper<>();
        usersWrapper.ne(Users::getStatus, UserConstants.INACTIVE);
        if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
            usersWrapper.like(Users::getRealName, dto.getRealName());
        }
        if (dto.getDepartment() != null && !dto.getDepartment().isEmpty()) {
            usersWrapper.like(Users::getDepartment, dto.getDepartment());
        }
        List<Users> users = userService.list(usersWrapper);
        if (users.isEmpty()) {
            throw new UserException.NoSubordinatesException();
        }
        Map<Long,Users> usersMap = users.stream().collect(Collectors.toMap(Users::getId, user -> user));
        List<Long> userIds = users.stream().map(Users::getId).collect(Collectors.toList());

        LambdaQueryWrapper<AttendanceRecords> attendanceWrapper = new LambdaQueryWrapper<>();
        attendanceWrapper.in(AttendanceRecords::getUserId, userIds)
                .eq(AttendanceRecords::getRecordDate, dto.getDay())
                .orderByAsc(AttendanceRecords::getDepartment)
                .orderByAsc(AttendanceRecords::getRecordDate);
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            attendanceWrapper.eq(AttendanceRecords::getStatus, dto.getStatus());
        }
        List<AttendanceRecords> records = list(attendanceWrapper);
        List<AttendanceListVO> vos = new ArrayList<>();
        for (AttendanceRecords record : records) {
            AttendanceListVO vo = new AttendanceListVO();
            vo.setId(record.getId());
            vo.setUserId(record.getUserId());
            vo.setRealName(usersMap.get(record.getUserId()).getRealName());
            vo.setRecordDate(record.getRecordDate());
            vo.setDepartment(usersMap.get(record.getUserId()).getDepartment());
            vo.setStatus(record.getStatus());
            vos.add(vo);
        }
        return vos;
    }

    //获取HR的月度考勤
    @Override
    public List<AttendanceListVO> hrGetMonthlyAttendanceRecords(AttendanceMonthListSelectDTO dto) {
        if (dto.getMonth() < 0 || dto.getMonth() > 12) {
            throw new CommonException.ParamErrorException("month");
        }
        if (dto.getMonth() == 0) {
            dto.setMonth(LocalDate.now().getMonthValue());
        }
        Users hr = userService.getById(SecurityUtil.getCurrentUserId());
        if (!hr.getStatus().equals(UserConstants.ACTIVE)) {
            throw new UserException.UserStatusException(hr.getStatus());
        }

        YearMonth yearMonth = YearMonth.of(LocalDate.now().getYear(), dto.getMonth());
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        LambdaQueryWrapper<Users> usersWrapper = new LambdaQueryWrapper<>();
        usersWrapper.ne(Users::getStatus, UserConstants.INACTIVE);
        if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
            usersWrapper.like(Users::getRealName, dto.getRealName());
        }
        if (dto.getDepartment() != null && !dto.getDepartment().isEmpty()) {
            usersWrapper.like(Users::getDepartment, dto.getDepartment());
        }
        List<Users> users = userService.list(usersWrapper);
        if (users.isEmpty()) {
            throw new UserException.NoSubordinatesException();
        }
        Map<Long,Users> usersMap = users.stream().collect(Collectors.toMap(Users::getId, user -> user));
        List<Long> userIds = users.stream().map(Users::getId).collect(Collectors.toList());

        LambdaQueryWrapper<AttendanceRecords> attendanceWrapper = new LambdaQueryWrapper<>();
        attendanceWrapper.in(AttendanceRecords::getUserId, userIds)
                .between(AttendanceRecords::getRecordDate, start, end);
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            attendanceWrapper.eq(AttendanceRecords::getStatus, dto.getStatus());
        }
        List<AttendanceRecords> records = list(attendanceWrapper);
        List<AttendanceListVO> vos = new ArrayList<>();

        for (AttendanceRecords record : records) {
            AttendanceListVO vo = new AttendanceListVO();
            vo.setId(record.getId());
            vo.setUserId(record.getUserId());
            vo.setRealName(usersMap.get(record.getUserId()).getRealName());
            vo.setRecordDate(record.getRecordDate());
            vo.setDepartment(usersMap.get(record.getUserId()).getDepartment());
            vo.setStatus(record.getStatus());
            vos.add(vo);
        }
        return vos;
    }
}
