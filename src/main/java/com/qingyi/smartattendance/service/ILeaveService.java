package com.qingyi.smartattendance.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.qingyi.smartattendance.domain.dto.LeaveApprovedDTO;
import com.qingyi.smartattendance.domain.dto.LeavePageDTO;
import com.qingyi.smartattendance.domain.dto.LeaveSaveDTO;
import com.qingyi.smartattendance.domain.po.LeaveApplications;
import com.qingyi.smartattendance.domain.result.PageResult;
import com.qingyi.smartattendance.domain.vo.LeaveDetailVO;
import com.qingyi.smartattendance.domain.vo.LeaveListVO;

import java.time.LocalDateTime;
import java.util.List;

public interface ILeaveService extends IService<LeaveApplications> {
    void saveLeaveApplication(LeaveSaveDTO dto);

    void deleteLeaveApplication();

    void cancelLeaveApplication();

    List<LeaveListVO> listLeaveApplication();

    LeaveDetailVO userLeaveApplicationDetail(Long id);

    void approvalLeaveApplication(LeaveApprovedDTO dto);

    PageResult leaderPageLeaveApplication(LeavePageDTO dto);

    LeaveDetailVO leaderLeaveApplicationDetail(Long id);

    PageResult hrPageLeaveApplication(LeavePageDTO dto);

    LeaveDetailVO hrLeaveApplicationDetail(Long id);

    void setStatusActive(Long id);

    void setStatusComplete(Long id, LocalDateTime now);

    void endLeave(LocalDateTime now);
}
