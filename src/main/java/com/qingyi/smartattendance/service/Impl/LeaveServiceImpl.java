package com.qingyi.smartattendance.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.qingyi.smartattendance.common.constants.LeaveConstants;
import com.qingyi.smartattendance.common.constants.UserConstants;
import com.qingyi.smartattendance.domain.dto.LeaveApprovedDTO;
import com.qingyi.smartattendance.domain.dto.LeavePageDTO;
import com.qingyi.smartattendance.domain.dto.LeaveSaveDTO;
import com.qingyi.smartattendance.domain.po.LeaveApplications;
import com.qingyi.smartattendance.domain.po.Users;
import com.qingyi.smartattendance.domain.result.PageResult;
import com.qingyi.smartattendance.domain.vo.LeaveDetailVO;
import com.qingyi.smartattendance.domain.vo.LeaveListVO;
import com.qingyi.smartattendance.common.exception.CommonException;
import com.qingyi.smartattendance.common.exception.LeaveException;
import com.qingyi.smartattendance.common.exception.UserException;
import com.qingyi.smartattendance.mapper.LeaveMapper;
import com.qingyi.smartattendance.service.ILeaveService;
import com.qingyi.smartattendance.service.INotificationService;
import com.qingyi.smartattendance.service.IUserService;
import com.qingyi.smartattendance.utils.MyBeanUtil;
import com.qingyi.smartattendance.utils.RedisDistributedLock;
import com.qingyi.smartattendance.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveServiceImpl extends ServiceImpl<LeaveMapper, LeaveApplications> implements ILeaveService {

    private final IUserService userService;
    private final INotificationService notificationService;
    private final RedisDistributedLock redisDistributedLock;

    @Value("${app.default.hr.id}")  // 默认值2
    private Long defaultHrId;

    // 新建请假申请
    @Override
    public void saveLeaveApplication(LeaveSaveDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        String lockKey = "lock:leave:apply:user:" + userId;
        String requestId = UUID.randomUUID().toString();

        // ========== 1. 尝试获取分布式锁 ==========
        if (!redisDistributedLock.tryLock(lockKey, requestId, 5)) {
            log.warn("用户 {} 重复提交请假申请，已拦截", userId);
            throw new CommonException.SystemBusy();
        }

        try{
            // ========== 2. 参数校验 ==========
            LocalDate leaveStartDate = dto.getStartTime().toLocalDate();
            LocalDate leaveEndDate = dto.getEndTime().toLocalDate();
            if (leaveStartDate.isBefore(LocalDate.now()) || leaveEndDate.isBefore(LocalDate.now())) {
                throw new LeaveException.LeaveDatePastException();
            }
            if (dto.getLeaveType() == null) {
                throw new CommonException.ParamIsEmptyException("leaveType");
            }
            if (dto.getStartTime() == null) {
                throw new CommonException.ParamIsEmptyException("startTime");
            }
            if (dto.getEndTime() == null) {
                throw new CommonException.ParamIsEmptyException("endTime");
            }
            if (dto.getReason() == null || dto.getReason().isEmpty()) {
                throw new CommonException.ParamIsEmptyException("reason");
            }

            if (dto.getStartTime().isBefore(LocalDateTime.now()) || dto.getEndTime().isBefore(LocalDateTime.now())) {
                throw new CommonException.ParamErrorException("startTime、endTime");
            }
            if (dto.getStartTime().isAfter(dto.getEndTime())) {
                throw new CommonException.ParamErrorException("startTime、endTime");
            }

            // ========== 3. 双重检查：再次确认是否有进行中的请假（防止锁等待期间其他请求已插入） ==========
            LambdaQueryWrapper<LeaveApplications> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LeaveApplications::getUserId, userId)
                    .in(LeaveApplications::getStatus,
                            Arrays.asList(LeaveConstants.PENDING,
                                    LeaveConstants.APPROVED,
                                    LeaveConstants.ACTIVE));
            if (count(wrapper) > 0) {
                throw new LeaveException.PendingExistException();
            }

            // ========== 4. 业务逻辑 ==========
            Users user = userService.getById(userId);
            if (!user.getStatus().equals(UserConstants.ACTIVE)) {
                throw new UserException.UserStatusException();
            }
            Users leader = userService.getById(user.getDirectLeaderId());
            if (leader == null) {
                throw new UserException.UserNotExistException(user.getDirectLeaderId());
            }
            LeaveApplications leaveApplication = new LeaveApplications();
            if (!leader.getStatus().equals(UserConstants.ACTIVE)) {
                leaveApplication.setApproverId(defaultHrId);//默认为hr
            } else {
                leaveApplication.setApproverId(user.getDirectLeaderId());
            }

            MyBeanUtil.copyNonNullProperties(dto, leaveApplication);
            leaveApplication.setUserId(user.getId());
            leaveApplication.setDepartment(user.getDepartment());
            leaveApplication.setStatus(LeaveConstants.PENDING);
            leaveApplication.setCreateTime(LocalDateTime.now());
            leaveApplication.setUpdateTime(LocalDateTime.now());
            save(leaveApplication);

            // ========== 5. 发送通知 ==========
            try {
                notificationService.sendLeaveApplicationNotification(
                        user.getId(),
                        leaveApplication.getApproverId(),
                        leaveApplication.getId()
                );
            } catch (Exception e) {
                log.error("发送请假申请通知失败，但不影响主要业务", e);
            }
        } finally {
        // ========== 6. 释放锁 ==========
        redisDistributedLock.releaseLock(lockKey, requestId);
        }
    }

    private LeaveApplications getPendingLeaveOrThrow() {
        LambdaQueryWrapper<LeaveApplications> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveApplications::getUserId, SecurityUtil.getCurrentUserId())
                .eq(LeaveApplications::getStatus, LeaveConstants.PENDING);
        LeaveApplications leave = getOne(wrapper);

        if (leave == null) {
            throw new LeaveException.LeaveNotExistException("没有待审批的请假申请");
        }
        return leave;
    }

    //删除请假申请
    @Override
    public void deleteLeaveApplication() {
        LeaveApplications leave = getPendingLeaveOrThrow();
        removeById(leave.getId());
    }

    //取消请假
    @Override
    public void cancelLeaveApplication() {
        LeaveApplications leave = getPendingLeaveOrThrow();
        leave.setStatus(LeaveConstants.CANCELED);
        leave.setUpdateTime(LocalDateTime.now());
        updateById(leave);
    }

    // 手动结束请假申请
    @Override
    @Transactional
    public void endLeave(LocalDateTime now) {
        Users user = userService.getById(SecurityUtil.getCurrentUserId());
        if (user == null) {
            throw new UserException.UserNotExistException(SecurityUtil.getCurrentUserId());
        }
        if (!user.getStatus().equals(UserConstants.LEAVE)) {
            throw new UserException.UserStatusException();
        }
        LambdaQueryWrapper<LeaveApplications> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                .eq(LeaveApplications::getUserId, user.getId());
        if (count(queryWrapper) == 0) {
            throw new LeaveException.LeaveNotExistException("您没有进行中的请假申请");
        }
        LambdaUpdateWrapper<LeaveApplications> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                .eq(LeaveApplications::getUserId, user.getId())
                .set(LeaveApplications::getStatus, LeaveConstants.COMPLETE)
                .set(LeaveApplications::getEndTime, now)
                .set(LeaveApplications::getUpdateTime, now);
        update(updateWrapper);
        userService.setStatusResumed(user.getId());
    }

    // 列出请假申请
    @Override
    public List<LeaveListVO> listLeaveApplication() {
        LambdaQueryWrapper<LeaveApplications> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveApplications::getUserId, SecurityUtil.getCurrentUserId());
        String realName = userService.getById(SecurityUtil.getCurrentUserId()).getRealName();
        List<LeaveApplications> leaveApplications = list(wrapper);
        List<LeaveListVO> vos = new ArrayList<>();
        for (LeaveApplications leaveApplication : leaveApplications) {
            LeaveListVO vo = new LeaveListVO();
            MyBeanUtil.copyNonNullProperties(leaveApplication, vo);
            vo.setRealName(realName);
            vos.add(vo);
        }
        return vos;
    }

    // 请假申请详情
    @Override
    public LeaveDetailVO userLeaveApplicationDetail(Long id) {
        LeaveDetailVO vo = new LeaveDetailVO();
        LeaveApplications leaveApplication = getById(id);
        if (leaveApplication == null) {
            throw new LeaveException.LeaveNotExistException(id);
        }
        if (!leaveApplication.getUserId().equals(SecurityUtil.getCurrentUserId())) {
            throw new UserException.NotCurrentUserException();
        }
        MyBeanUtil.copyNonNullProperties(leaveApplication, vo);
        return vo;
    }

    private LeaveListVO convertToVO(LeaveApplications leave, Map<Long, Users> userMap) {
        LeaveListVO vo = new LeaveListVO();
        MyBeanUtil.copyNonNullProperties(leave, vo);
        Users user = userMap.get(leave.getUserId());
        vo.setRealName(user != null ? user.getRealName() : "未知");
        return vo;
    }

    // 审批请假申请
    @Override
    @Transactional
    public void approvalLeaveApplication(LeaveApprovedDTO dto) {
        if (dto.getId() == null) {
            throw new CommonException.ParamIsEmptyException("id");
        }
        if (dto.getApprovalComment() == null || dto.getApprovalComment().isEmpty()) {
            throw new CommonException.ParamIsEmptyException("approvalComment");
        }
        if (dto.getStatus() == null || dto.getStatus().isEmpty()) {
            throw new CommonException.ParamIsEmptyException("status");
        }
        if (!dto.getStatus().equals(LeaveConstants.APPROVED) && !dto.getStatus().equals(LeaveConstants.REJECTED)) {
            throw new CommonException.ParamErrorException("status");
        }
        LeaveApplications leaveApplication = getById(dto.getId());
        if (leaveApplication == null) {
            throw new LeaveException.LeaveNotExistException(dto.getId());
        }
        if (!leaveApplication.getApproverId().equals(SecurityUtil.getCurrentUserId())) {
            throw new UserException.NotCurrentUserLeaderException();
        }
        if (!leaveApplication.getStatus().equals(LeaveConstants.PENDING)) {
            throw new LeaveException.LeaveStatusErrorException();
        }
        LambdaUpdateWrapper<LeaveApplications> leaveUpdateWrapper = new LambdaUpdateWrapper<>();
        LocalDateTime now = LocalDateTime.now();
        leaveUpdateWrapper.eq(LeaveApplications::getId, dto.getId())
                .set(LeaveApplications::getApprovalComment, dto.getApprovalComment())
                .set(LeaveApplications::getStatus, dto.getStatus())
                .set(LeaveApplications::getApprovedTime, now)
                .set(LeaveApplications::getUpdateTime, now);
        update(leaveUpdateWrapper);

        // WebSocket推送 - 新增
        try {
            notificationService.sendLeaveApprovalNotification(
                    leaveApplication.getUserId(),
                    SecurityUtil.getCurrentUserId(),
                    leaveApplication.getId(),
                    dto.getStatus()
            );
        } catch (Exception e) {
            log.error("发送审批结果通知失败，但不影响主要业务", e);
        }
    }

    // 领导分页列出请假申请
    @Override
    public PageResult leaderPageLeaveApplication(LeavePageDTO dto) {
        if (dto.getPageNum() == null || dto.getPageNum() < 1) {
            dto.setPageNum(1);
        }
        if (dto.getPageSize() == null || dto.getPageSize() < 1) {
            dto.setPageSize(5);
        }
        // 1. 创建分页对象
        Page<LeaveApplications> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        // 2. 创建查询条件
        LambdaQueryWrapper<LeaveApplications> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveApplications::getApproverId, SecurityUtil.getCurrentUserId());
        if (dto.getLeaveType() != null && !dto.getLeaveType().isEmpty()) {
            wrapper.eq(LeaveApplications::getLeaveType, dto.getLeaveType());
        }
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(LeaveApplications::getStatus, dto.getStatus());
        }
        // 3. 执行分页查询
        Page<LeaveApplications> entityPage = page(page, wrapper);
        // 4. 将实体列表转换为VO列表
        List<Long> userIds = entityPage.getRecords().stream()
                .map(LeaveApplications::getUserId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Users> userMap = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(Users::getId, Function.identity()));
        List<LeaveListVO> voList = entityPage.getRecords().stream()
                .map(record -> convertToVO(record, userMap))
                .collect(Collectors.toList());
        // 5. 返回PageResult
        return new PageResult(entityPage.getTotal(), voList);
    }

    // 领导查看请假申请详情
    @Override
    public LeaveDetailVO leaderLeaveApplicationDetail(Long id) {
        LeaveApplications leaveApplication = getById(id);
        if (leaveApplication == null) {
            throw new LeaveException.LeaveNotExistException(id);
        }
        if (!leaveApplication.getApproverId().equals(SecurityUtil.getCurrentUserId())) {
            throw new UserException.NotCurrentUserLeaderException();
        }
        LeaveDetailVO vo = new LeaveDetailVO();
        MyBeanUtil.copyNonNullProperties(leaveApplication, vo);
        vo.setRealName(userService.getById(leaveApplication.getUserId()).getRealName());
        return vo;
    }

    // HR列出请假申请
    @Override
    public PageResult hrPageLeaveApplication(LeavePageDTO dto) {
        if (dto.getPageNum() == null || dto.getPageNum() < 1) {
            dto.setPageNum(1);
        }
        if (dto.getPageSize() == null || dto.getPageSize() < 1) {
            dto.setPageSize(5);
        }
        Users user = userService.getById(SecurityUtil.getCurrentUserId());
        if (!user.getRole().equals(UserConstants.USER_ROLE_HR)) {
            throw new UserException.RoleErrorException();
        }
        // 1. 创建分页对象
        Page<LeaveApplications> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        // 2. 创建查询条件
        LambdaQueryWrapper<LeaveApplications> wrapper = new LambdaQueryWrapper<>();
        if (dto.getLeaveType() != null && !dto.getLeaveType().isEmpty()) {
            wrapper.eq(LeaveApplications::getLeaveType, dto.getLeaveType());
        }
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(LeaveApplications::getStatus, dto.getStatus());
        }
        if (dto.getDepartment() != null && !dto.getDepartment().isEmpty()) {
            wrapper.eq(LeaveApplications::getDepartment, dto.getDepartment());
        }
        // 3. 执行分页查询
        Page<LeaveApplications> entityPage = this.page(page, wrapper);
        // 4. 将实体列表转换为VO列表
        List<Long> userIds = entityPage.getRecords().stream()
                .map(LeaveApplications::getUserId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, Users> userMap = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(Users::getId, Function.identity()));
        List<LeaveListVO> voList = entityPage.getRecords().stream()
                .map(record -> convertToVO(record, userMap))
                .collect(Collectors.toList());
        // 5. 返回PageResult
        return new PageResult(entityPage.getTotal(), voList);
    }

    // HR查看请假申请详情
    @Override
    public LeaveDetailVO hrLeaveApplicationDetail(Long id) {
        Users user = userService.getById(SecurityUtil.getCurrentUserId());
        if (!user.getRole().equals(UserConstants.USER_ROLE_HR)) {
            throw new UserException.RoleErrorException();
        }
        LeaveApplications leaveApplication = getById(id);
        if (leaveApplication == null) {
            throw new LeaveException.LeaveNotExistException(id);
        }
        LeaveDetailVO vo = new LeaveDetailVO();
        MyBeanUtil.copyNonNullProperties(leaveApplication, vo);
        vo.setRealName(userService.getById(leaveApplication.getUserId()).getRealName());
        return vo;
    }

    // 设置请假申请为生效
    @Override
    public void setStatusActive(Long id) {
        LeaveApplications leaveApplication = getById(id);
        if (leaveApplication == null) {
            throw new LeaveException.LeaveNotExistException(id);
        }
        if (!leaveApplication.getStatus().equals(LeaveConstants.APPROVED)) {
            throw new LeaveException.LeaveStatusErrorException();
        }
        LambdaUpdateWrapper<LeaveApplications> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(LeaveApplications::getId, id)
                .set(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                .set(LeaveApplications::getUpdateTime, LocalDateTime.now());
        update( updateWrapper);
    }

    // 设置请假申请为完成
    @Override
    public void setStatusComplete(Long id, LocalDateTime now) {
        LeaveApplications leaveApplication = getById(id);
        if (leaveApplication == null) {
            throw new LeaveException.LeaveNotExistException(id);
        }

        // 保存原始结束时间（用于通知）
        LocalDateTime originalEndTime = leaveApplication.getEndTime();

        // 1. 更新数据库
        LambdaUpdateWrapper<LeaveApplications> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(LeaveApplications::getId, id)
                .set(LeaveApplications::getEndTime, now)
                .set(LeaveApplications::getStatus, LeaveConstants.COMPLETE)
                .set(LeaveApplications::getUpdateTime, LocalDateTime.now());
        update(updateWrapper);

        // 2. 发送WebSocket通知（如果延迟超过1分钟）
        long delayMinutes = Duration.between(originalEndTime, now).toMinutes();
        if (delayMinutes > 1) {
            try {
                notificationService.sendLeaveEndDelayNotification(
                        leaveApplication.getUserId(),
                        id,
                        originalEndTime,
                        now
                );
                log.info("请假ID={}结束延迟{}分钟，已发送通知", id, delayMinutes);
            } catch (Exception e) {
                log.error("发送请假结束延迟通知失败，但不影响主要业务: {}", e.getMessage(), e);
            }
        }
    }
}
