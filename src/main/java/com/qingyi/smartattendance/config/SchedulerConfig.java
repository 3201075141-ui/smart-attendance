package com.qingyi.smartattendance.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qingyi.smartattendance.common.constants.AttendanceConstants;
import com.qingyi.smartattendance.common.constants.LeaveConstants;
import com.qingyi.smartattendance.common.constants.UserConstants;
import com.qingyi.smartattendance.domain.po.AttendanceRecords;
import com.qingyi.smartattendance.domain.po.LeaveApplications;
import com.qingyi.smartattendance.domain.po.Users;
import com.qingyi.smartattendance.common.exception.UserException;
import com.qingyi.smartattendance.domain.vo.RuleVO;
import com.qingyi.smartattendance.service.IAttendanceService;
import com.qingyi.smartattendance.service.ILeaveService;
import com.qingyi.smartattendance.service.IRuleService;
import com.qingyi.smartattendance.service.IUserService;
import com.qingyi.smartattendance.service.Impl.CalendarServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class SchedulerConfig {

    private final CalendarServiceImpl calendarService;
    private final IUserService userService;
    private final ILeaveService leaveService;
    private final IAttendanceService attendanceService;
    private final IRuleService ruleService;

    /**
     * 启动时自动同步日历数据
     *
     * 注意：本地开发已注释此方法，因为频繁重启服务调用外部api
     */
/*    @Bean
    public ApplicationRunner startupCalendarSync() {
        return args -> {
            log.info("应用启动，检查日历数据同步配置...");

            // 启动时只同步当前年份数据
            boolean success = calendarService.initCalendarData();
            if (success) {
                log.info("年节假日数据初始化成功");
            } else {
                log.error("年节假日数据初始化失败");
            }
        };
    }*/

    /**
     * 每年1月1日凌晨1点同步全年数据
     */
    @Scheduled(cron = "0 0 1 1 1 ?")  // 1月1日 1:00:00
    public void syncYearlyCalendar() {
        int year = LocalDate.now().getYear();
        log.info("定时任务：同步{}年节假日数据...", year);

        boolean success = calendarService.syncWithRetry(year, 3);

        if (success) {
            log.info("{}年节假日数据同步成功", year);
        } else {
                log.error("{}年节假日数据同步失败", year);
        }
    }

    /**
     * 每十分钟时同步员工状态和请假状态数据
     */
    @Transactional
    @Scheduled(cron = "0 */10 7-18 * * ?")
    public void syncEmployeeAndLeaveStatus() {
        log.info("开始同步员工状态和请假状态...");

        LocalDateTime now = LocalDateTime.now();
        int activatedCount = 0;
        int completedCount = 0;
        int expiredCount = 0;
        int correctedCount = 0;  // 新增：修复计数
        long startTime = System.currentTimeMillis();

        try {
            // 1. 处理所有"已批准且应开始"的请假
            LambdaQueryWrapper<LeaveApplications> startWrapper = new LambdaQueryWrapper<>();
            startWrapper.eq(LeaveApplications::getStatus, LeaveConstants.APPROVED)
                    .le(LeaveApplications::getStartTime, now)
                    .orderByAsc(LeaveApplications::getStartTime);
            List<LeaveApplications> pendingStarts = leaveService.list(startWrapper);

            for (LeaveApplications leave : pendingStarts) {
                //  检查是否完全过期
                if (leave.getEndTime().isBefore(now)) {
                    // 情况A：请假已完全过期（开始和结束都在过去）
                    leaveService.setStatusComplete(leave.getId(), now);
                    expiredCount++;

                    //检查员工状态
                    Users user = userService.getById(leave.getUserId());
                    if (user == null) {
                        throw new UserException.UserNotExistException(leave.getUserId());
                    }
                    if (user.getStatus().equals(UserConstants.LEAVE)) {
                        userService.setStatusActive(user.getId());
                    }
                    log.warn("处理已过期请假：员工ID={}, 请假ID={}, 时间={}~{}",
                            leave.getUserId(), leave.getId(),
                            leave.getStartTime(), leave.getEndTime());
                } else {
                    // 情况B：正常生效中请假
                    leaveService.setStatusActive(leave.getId());
                    userService.setStatusLeave(leave.getUserId());
                    activatedCount++;
                    //处理工作日的自动下班
                    RuleVO rule = ruleService.getActiveRule();
                    if (calendarService.isWorkday(LocalDate.from(leave.getStartTime())) && (!LocalTime.now().isBefore(rule.getWorkStartTime()) && !LocalTime.now().isAfter(rule.getWorkEndTime()))) {
                        LambdaQueryWrapper<AttendanceRecords> wrapper = new LambdaQueryWrapper<>();
                        wrapper.eq(AttendanceRecords :: getUserId, leave.getUserId())
                                .eq(AttendanceRecords :: getRecordDate,  LocalDate.now());
                        AttendanceRecords attendanceRecords =  attendanceService.getOne(wrapper);
                        if (attendanceRecords == null) {
                            attendanceRecords =  new AttendanceRecords();
                            attendanceRecords.setUserId(leave.getUserId());
                            attendanceRecords.setRecordDate(LocalDate.now());
                            attendanceRecords.setClockOutTime(LocalTime.now());
                            attendanceRecords.setDepartment(leave.getDepartment());
                            attendanceRecords.setStatus(AttendanceConstants.NOT_CLOCK_IN);
                            attendanceRecords.setCreateTime(LocalDateTime.now());
                            attendanceRecords.setUpdateTime(LocalDateTime.now());
                            attendanceService.save(attendanceRecords);
                        }else {
                            attendanceRecords.setClockOutTime(LocalTime.now());
                            attendanceRecords.setStatus(AttendanceConstants.NORMAL);
                            attendanceRecords.setUpdateTime(LocalDateTime.now());
                            attendanceService.updateById(attendanceRecords);
                        }
                    }
                    //同步补齐员工当日的考勤
                    log.debug("请假生效：员工ID={}, 请假ID={}",
                            leave.getUserId(), leave.getId());
                }
            }

            // 2. 处理应该结束的请假（生效中 -> 已完成）
            //需要同步员工请假结束时间，防止由于时效性导致的问题
            LambdaQueryWrapper<LeaveApplications> endWrapper = new LambdaQueryWrapper<>();
            endWrapper.eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                    .lt(LeaveApplications::getEndTime, now)
                    .orderByAsc(LeaveApplications::getEndTime);
            List<LeaveApplications> activeLeaves = leaveService.list(endWrapper);

            // 批量获取员工信息优化
            List<Long> userIds = activeLeaves.stream()
                    .map(LeaveApplications::getUserId)
                    .distinct()
                    .collect(Collectors.toList());

            Map<Long, Users> userMap = new HashMap<>();
            if (!userIds.isEmpty()) {
                List<Users> users = userService.listByIds(userIds);
                userMap = users.stream()
                        .collect(Collectors.toMap(Users::getId, Function.identity()));
            }

            for (LeaveApplications leave : activeLeaves) {
                leaveService.setStatusComplete(leave.getId(), now);

                // 恢复员工状态
                Users user = userMap.get(leave.getUserId());
                if (user != null && UserConstants.LEAVE.equals(user.getStatus())) {
                    userService.setStatusResumed(leave.getUserId());
                }
                completedCount++;
                log.debug("请假完成：员工ID={}, 请假ID={}",
                        leave.getUserId(), leave.getId());
            }

            // 3. 检查1：所有生效中的请假，对应员工必须是leave状态
            LambdaQueryWrapper<LeaveApplications> syncLeaveWrapper = new LambdaQueryWrapper<>();
            syncLeaveWrapper.eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                    .le(LeaveApplications::getStartTime, now)
                    .gt(LeaveApplications::getEndTime, now);

            List<LeaveApplications> syncActiveLeaves = leaveService.list(syncLeaveWrapper);

            // 批量查询员工，优化性能
            List<Long> syncUserIds = syncActiveLeaves.stream()
                    .map(LeaveApplications::getUserId)
                    .distinct()
                    .collect(Collectors.toList());

            Map<Long, Users> syncUserMap = new HashMap<>();
            if (!syncUserIds.isEmpty()) {
                List<Users> users = userService.listByIds(syncUserIds);
                syncUserMap = users.stream()
                        .collect(Collectors.toMap(Users::getId, Function.identity()));
            }

            for (LeaveApplications leave : syncActiveLeaves) {
                Users user = syncUserMap.get(leave.getUserId());
                if (user == null) {
                    log.error("员工不存在：请假ID={}对应的员工ID={}不存在", leave.getId(), leave.getUserId());
                    continue;
                }
                if (!UserConstants.LEAVE.equals(user.getStatus())) {
                    userService.setStatusLeave(leave.getUserId());
                    correctedCount++;
                    log.warn("状态修复A：请假ID={}生效中，但员工ID={}状态为{}，已修正为leave",
                            leave.getId(), user.getId(), user.getStatus());
                }
            }

            // 4. 检查2：所有leave状态的员工，必须有生效中的请假
            LambdaQueryWrapper<Users> syncUserWrapper = new LambdaQueryWrapper<>();
            syncUserWrapper.eq(Users::getStatus, UserConstants.LEAVE);
            List<Users> syncLeaveUsers = userService.list(syncUserWrapper);

            for (Users user : syncLeaveUsers) {
                long activeLeaveCount = leaveService.count(
                        new LambdaQueryWrapper<LeaveApplications>()
                                .eq(LeaveApplications::getUserId, user.getId())
                                .eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                                .le(LeaveApplications::getStartTime, now)
                                .gt(LeaveApplications::getEndTime, now)
                );

                if (activeLeaveCount == 0) {
                    userService.setStatusResumed(user.getId());
                    correctedCount++;
                    log.warn("状态修复B：员工ID={}状态为leave但没有生效中的请假，已恢复状态",
                            user.getId());
                }
            }

            long costTime = System.currentTimeMillis() - startTime;
            log.info("状态同步完成：生效{}个，完成{}个，过期{}个，修复{}个，耗时{}ms",
                    activatedCount, completedCount, expiredCount, correctedCount, costTime);

        } catch (Exception e) {
            log.error("同步员工状态和请假状态失败，时间: {}, 错误: {}",
                    now, e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    @Scheduled(cron = "0 0 22 * * ? ")
    public void attendanceDailyProcessor() {
        log.info("开始执行考勤每日处理任务");
        LocalDate today = LocalDate.now();

        // 获取所有员工
        List<Users> users = userService.list();
        int processedCount = 0;
        int holidayCount = 0;
        int absentCount = 0;
        int missingClockOutCount = 0;
        int resumedCount = 0;
        int leaveCount = 0;

        try {

            // 1. 检查是否为工作日
            if (calendarService.isWorkday(today)) {
                log.info("{} 是工作日，处理异常考勤", today);

                // 工作日逻辑：处理员工的异常考勤
                for (Users user : users) {
                    // 跳过离职员工
                    if (UserConstants.INACTIVE.equals(user.getStatus())) {
                        processedCount++;
                        continue;
                    }

                    // 查询当天的考勤记录
                    LambdaQueryWrapper<AttendanceRecords> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(AttendanceRecords::getUserId, user.getId())
                            .eq(AttendanceRecords::getRecordDate, today);
                    AttendanceRecords record = attendanceService.getOne(queryWrapper);

                    // 处理请假员工
                    if (UserConstants.LEAVE.equals(user.getStatus())) {
                        if (record == null) {
                            // 请假员工没有记录 → 创建请假记录
                            AttendanceRecords newRecord = new AttendanceRecords();
                            newRecord.setUserId(user.getId());
                            newRecord.setRecordDate(today);
                            newRecord.setDepartment(user.getDepartment());
                            newRecord.setStatus(AttendanceConstants.LEAVE);
                            newRecord.setCreateTime(LocalDateTime.now());
                            newRecord.setUpdateTime(LocalDateTime.now());
                            attendanceService.save(newRecord);

                            leaveCount++;
                            log.info("请假员工 {} 创建请假考勤记录", user.getRealName());
                        }
                    }
                    // 处理活跃/复工员工
                    else if (UserConstants.ACTIVE.equals(user.getStatus()) ||
                            UserConstants.WORK_RESUMED.equals(user.getStatus())) {

                        if (record == null) {
                            // 没有考勤记录 → 缺勤
                            AttendanceRecords newRecord = new AttendanceRecords();
                            newRecord.setUserId(user.getId());
                            newRecord.setRecordDate(today);
                            newRecord.setDepartment(user.getDepartment());
                            newRecord.setStatus(AttendanceConstants.NOT_ATTENDANCE);
                            newRecord.setCreateTime(LocalDateTime.now());
                            newRecord.setUpdateTime(LocalDateTime.now());
                            attendanceService.save(newRecord);

                            absentCount++;
                            log.info("活跃员工 {} 无考勤记录，标记为缺勤", user.getRealName());
                        } else {
                            // 检查是否漏打下班卡
                            LocalTime clockInTime = record.getClockInTime();
                            LocalTime clockOutTime = record.getClockOutTime();

                            // 有上班卡但没有下班卡 → 直接标记为漏下班卡
                            if (clockInTime != null && clockOutTime == null) {
                                record.setStatus(AttendanceConstants.NOT_CLOCK_OUT);
                                record.setUpdateTime(LocalDateTime.now());
                                attendanceService.updateById(record);

                                missingClockOutCount++;
                                log.info("员工 {} 漏打下班卡，状态更新为: 未打下班卡", user.getRealName());
                            }
                            // 有完整打卡记录的不处理，保持原状态
                        }
                    }

                    processedCount++;
                }

                log.info("工作日异常考勤处理完成：处理{}人，复工转活跃{}人，缺勤{}人，漏下班卡{}人，请假{}人",
                        processedCount, resumedCount, absentCount, missingClockOutCount, leaveCount);

            } else {
                // 2. 非工作日逻辑：处理假日状态
                log.info("{} 是非工作日，处理假日状态", today);

                for (Users user : users) {
                    // 跳过离职员工（离职员工不需要处理假日考勤）
                    if (UserConstants.INACTIVE.equals(user.getStatus())) {
                        processedCount++;
                        continue;
                    }

                    // 查询当天的考勤记录
                    LambdaQueryWrapper<AttendanceRecords> queryWrapper = new LambdaQueryWrapper<>();
                    queryWrapper.eq(AttendanceRecords::getUserId, user.getId())
                            .eq(AttendanceRecords::getRecordDate, today);
                    AttendanceRecords record = attendanceService.getOne(queryWrapper);

                    if (record == null) {
                        // 没有记录 → 创建假日记录
                        AttendanceRecords newRecord = new AttendanceRecords();
                        newRecord.setUserId(user.getId());
                        newRecord.setRecordDate(today);
                        newRecord.setDepartment(user.getDepartment());
                        newRecord.setStatus(AttendanceConstants.HOLIDAY);
                        newRecord.setCreateTime(LocalDateTime.now());
                        newRecord.setUpdateTime(LocalDateTime.now());
                        attendanceService.save(newRecord);

                        holidayCount++;
                        log.debug("为员工 {} 创建假日记录", user.getRealName());
                    } else {
                        // 理论上不应该有考勤记录，但以防万一：如果是请假状态，保持原状；否则改为假日
                        String currentStatus = record.getStatus();
                        if (AttendanceConstants.LEAVE.equals(currentStatus)) {
                            log.debug("员工 {} 处于请假状态，保持原状态", user.getRealName());
                        } else {
                            // 其他状态：更新为假日
                            record.setStatus(AttendanceConstants.HOLIDAY);
                            record.setUpdateTime(LocalDateTime.now());
                            attendanceService.updateById(record);

                            holidayCount++;
                            log.debug("更新员工 {} 考勤为假日", user.getRealName());
                        }
                    }

                    processedCount++;
                }

                log.info("非工作日处理完成：处理{}人，复工转活跃{}人，标记假日{}人",
                        processedCount, resumedCount, holidayCount);
            }

        } catch (Exception e) {
            log.error("考勤每日处理失败", e);
            throw new RuntimeException("考勤处理失败", e);
        }
    }

    @Transactional
    @Scheduled(cron = "0 30 6 * * ? ")
    public void userRecoveryStatusDailyProcessor() {
        LambdaQueryWrapper<LeaveApplications> endWrapper = new LambdaQueryWrapper<>();
        endWrapper.eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                .lt(LeaveApplications::getEndTime, LocalDateTime.now())
                .orderByAsc(LeaveApplications::getEndTime);
        List<LeaveApplications> activeLeaves = leaveService.list(endWrapper);

        // 批量获取员工信息优化
        List<Long> userIds = activeLeaves.stream()
                .map(LeaveApplications::getUserId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Users> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<Users> users = userService.listByIds(userIds);
            userMap = users.stream()
                    .collect(Collectors.toMap(Users::getId, Function.identity()));
        }

        for (LeaveApplications leave : activeLeaves) {
            leaveService.setStatusComplete(leave.getId(), LocalDateTime.now());

            // 恢复员工状态
            Users user = userMap.get(leave.getUserId());
            if (user != null && UserConstants.LEAVE.equals(user.getStatus())) {
                userService.setStatusActive(leave.getUserId());
            }
        }
        List<Users> workResumedUsers = userService.list(new LambdaQueryWrapper<Users>().eq(Users::getStatus, UserConstants.WORK_RESUMED));
        for (Users user : workResumedUsers) {
            userService.setStatusActive(user.getId());
        }
    }
}