package com.qingyi.smartattendance.service;

import java.time.LocalDateTime;

public interface INotificationService {
    /**
     * 发送请假申请通知
     */
    void sendLeaveApplicationNotification(Long applicantId, Long approverId, Long leaveId);
    
    /**
     * 发送审批结果通知
     */
    void sendLeaveApprovalNotification(Long applicantId, Long approverId, Long leaveId, String status);

    /**
     * 发送请假结束延迟通知
     * @param userId 员工ID
     * @param leaveId 请假ID
     * @param originalEndTime 原始结束时间
     * @param actualEndTime 实际结束时间
     */
    void sendLeaveEndDelayNotification(Long userId, Long leaveId,
                                       LocalDateTime originalEndTime,
                                       LocalDateTime actualEndTime);
}