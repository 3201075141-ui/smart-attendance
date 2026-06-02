package com.qingyi.smartattendance.service.Impl;

import com.qingyi.smartattendance.config.WebSocketNotificationHandler;
import com.qingyi.smartattendance.common.constants.LeaveConstants;
import com.qingyi.smartattendance.domain.vo.WebSocketNotificationVO;
import com.qingyi.smartattendance.service.INotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements INotificationService {
    
    private final WebSocketNotificationHandler webSocketHandler;
    
    @Override
    public void sendLeaveApplicationNotification(Long applicantId, Long approverId, Long leaveId) {
        // 给审批人发送通知
        WebSocketNotificationVO notificationToApprover = new WebSocketNotificationVO();
        notificationToApprover.setType("LEAVE_APPLICATION");
        notificationToApprover.setTitle("新的请假申请");
        notificationToApprover.setContent("您收到一个新的请假申请，请及时审批");
        notificationToApprover.setDataId(leaveId);
        notificationToApprover.setDataType("LEAVE");
        
        webSocketHandler.sendNotificationToUser(approverId, notificationToApprover);
        log.info("已发送请假申请通知给审批人: {}", approverId);
        
        // 给申请人发送通知（确认提交成功）
        WebSocketNotificationVO notificationToApplicant = new WebSocketNotificationVO();
        notificationToApplicant.setType("LEAVE_SUBMITTED");
        notificationToApplicant.setTitle("请假申请已提交");
        notificationToApplicant.setContent("您的请假申请已成功提交，等待审批");
        notificationToApplicant.setDataId(leaveId);
        notificationToApplicant.setDataType("LEAVE");
        
        webSocketHandler.sendNotificationToUser(applicantId, notificationToApplicant);
        log.info("已发送请假提交确认通知给申请人: {}", applicantId);
    }
    
    @Override
    public void sendLeaveApprovalNotification(Long applicantId, Long approverId, Long leaveId, String status) {
        // 给申请人发送审批结果通知
        WebSocketNotificationVO notification = getWebSocketNotificationVO(leaveId, status);

        webSocketHandler.sendNotificationToUser(applicantId, notification);
        log.info("已发送审批结果通知给申请人: {}, 状态: {}", applicantId, status);
        
        // 给审批人发送确认通知（可选）
        WebSocketNotificationVO notificationToApprover = new WebSocketNotificationVO();
        notificationToApprover.setType("LEAVE_APPROVAL_CONFIRMED");
        notificationToApprover.setTitle("审批完成");
        notificationToApprover.setContent("您已完成请假申请的审批");
        notificationToApprover.setDataId(leaveId);
        notificationToApprover.setDataType("LEAVE");
        
        webSocketHandler.sendNotificationToUser(approverId, notificationToApprover);
        log.info("已发送审批确认通知给审批人: {}", approverId);
    }

    @NotNull
    private static WebSocketNotificationVO getWebSocketNotificationVO(Long leaveId, String status) {
        WebSocketNotificationVO notification = new WebSocketNotificationVO();
        notification.setType("LEAVE_APPROVAL_RESULT");
        notification.setDataId(leaveId);
        notification.setDataType("LEAVE");

        if (LeaveConstants.APPROVED.equals(status)) {
            notification.setTitle("请假申请已批准");
            notification.setContent("您的请假申请已获得批准");
        } else if (LeaveConstants.REJECTED.equals(status)) {
            notification.setTitle("请假申请被拒绝");
            notification.setContent("您的请假申请已被拒绝");
        }
        return notification;
    }

    @Override
    public void sendLeaveEndDelayNotification(Long userId, Long leaveId,
                                              LocalDateTime originalEndTime,
                                              LocalDateTime actualEndTime) {
        WebSocketNotificationVO notification = new WebSocketNotificationVO();
        notification.setType("LEAVE_END_DELAY");
        notification.setTitle("请假结束通知");

        // 计算延迟时间
        long delayMinutes = Duration.between(originalEndTime, actualEndTime).toMinutes();

        // 构建友好的通知内容
        String content = String.format(
                "您的请假已于 %s 结束\n" +
                        "系统处理稍有延迟（%d分钟）\n" +
                        "实际结束时间：%s\n" +
                        "请在 %s 前完成复工打卡",
                formatTime(originalEndTime),
                delayMinutes,
                formatTime(actualEndTime),
                formatTime(actualEndTime.plusMinutes(30)) // 假设30分钟打卡窗口
        );

        notification.setContent(content);
        notification.setDataId(leaveId);
        notification.setDataType("LEAVE");

        webSocketHandler.sendNotificationToUser(userId, notification);
        log.info("已发送请假结束延迟通知给员工: {}, 请假ID: {}", userId, leaveId);
    }

    // 辅助方法：格式化时间
    private String formatTime(LocalDateTime time) {
        if (time == null) return "";
        return time.toLocalTime().toString(); // 只显示时间部分，如 "08:19"
    }
}