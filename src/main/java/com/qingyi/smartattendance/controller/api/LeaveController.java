package com.qingyi.smartattendance.controller.api;

import com.qingyi.smartattendance.domain.dto.LeaveApprovedDTO;
import com.qingyi.smartattendance.domain.dto.LeavePageDTO;
import com.qingyi.smartattendance.domain.dto.LeaveSaveDTO;
import com.qingyi.smartattendance.domain.result.PageResult;
import com.qingyi.smartattendance.domain.result.Result;
import com.qingyi.smartattendance.domain.vo.LeaveDetailVO;
import com.qingyi.smartattendance.domain.vo.LeaveListVO;
import com.qingyi.smartattendance.service.ILeaveService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/leave")
@Api(tags = "请假管理")
@RequiredArgsConstructor
public class LeaveController {

    private final ILeaveService leaveService;

    @PostMapping("/emp")
    @ApiOperation("员工请假")
    public Result<String> saveLeaveApplication(@RequestBody LeaveSaveDTO dto) {
        log.info("员工请假:{}",dto);
        leaveService.saveLeaveApplication(dto);
        return Result.success("申请成功");
    }

    @DeleteMapping("/emp")
    @ApiOperation("员工删除请假")
    public Result<String> deleteLeaveApplication() {
        log.info("员工删除请假");
        leaveService.deleteLeaveApplication();
        return Result.success("删除成功");
    }

    @PutMapping("/emp/canceled")
    @ApiOperation("员工取消请假")
    public Result<String> cancelLeaveApplication() {
        log.info("员工取消请假");
        leaveService.cancelLeaveApplication();
        return Result.success("取消成功");
    }

    @PutMapping("/emp/end")
    @ApiOperation("员工结束请假")
    public Result<String> endLeaveApplication(@RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
                                                  LocalDateTime now) {
        log.info("员工结束请假:{}",now);
        leaveService.endLeave(now);
        return Result.success("结束成功");
    }

    @GetMapping("/emp/list")
    @ApiOperation("员工查看请假列表")
    public Result<List<LeaveListVO>> listLeaveApplication() {
        log.info("员工查看请假列表");
        return Result.success(leaveService.listLeaveApplication());
    }

    @GetMapping("/emp/detail/{id}")
    @ApiOperation("员工查看请假详情")
    public Result<LeaveDetailVO> userLeaveApplicationDetail(@PathVariable Long id) {
        log.info("员工查看请假详情:{}",id);
        return Result.success(leaveService.userLeaveApplicationDetail(id));
    }

    @PutMapping("/approval")
    @PreAuthorize("hasAnyRole('leader', 'hr')")
    @ApiOperation("审批申请")
    public Result<String> approvalLeaveApplication(@RequestBody LeaveApprovedDTO dto) {
        log.info("审批申请:{}",dto);
        leaveService.approvalLeaveApplication(dto);
        return Result.success("审批成功");
    }

    @PostMapping("/leader/page")
    @ApiOperation("领导查看请假列表")
    public Result<PageResult> leaderPageLeaveApplication(@RequestBody LeavePageDTO dto) {
        log.info("领导查看请假列表:{}",dto);
        return Result.success(leaveService.leaderPageLeaveApplication(dto));
    }

    @GetMapping("/leader/detail/{id}")
    @ApiOperation("领导查看请假详情")
    public Result<LeaveDetailVO> leaderLeaveApplicationDetail(@PathVariable Long id) {
        log.info("领导查看请假详情:{}",id);
        return Result.success(leaveService.leaderLeaveApplicationDetail(id));
    }

    @PostMapping("/hr/page")
    @ApiOperation("hr查看请假列表")
    public Result<PageResult> hrPageLeaveApplication(@RequestBody LeavePageDTO dto) {
        log.info("hr查看请假列表:{}",dto);
        return Result.success(leaveService.hrPageLeaveApplication(dto));
    }

    @GetMapping("/hr/detail/{id}")
    @ApiOperation("hr查看请假详情")
    public Result<LeaveDetailVO> hrLeaveApplicationDetail(@PathVariable Long id) {
        log.info("hr查看请假详情:{}",id);
        return Result.success(leaveService.hrLeaveApplicationDetail(id));
    }
}
