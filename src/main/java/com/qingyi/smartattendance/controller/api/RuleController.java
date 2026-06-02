package com.qingyi.smartattendance.controller.api;

import com.qingyi.smartattendance.domain.dto.RuleDTO;
import com.qingyi.smartattendance.domain.result.Result;
import com.qingyi.smartattendance.domain.vo.RuleVO;
import com.qingyi.smartattendance.service.IRuleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/rule")
@Api(tags = "考勤规则管理")
@RequiredArgsConstructor
public class RuleController {

    private final IRuleService ruleService;

    @GetMapping("/emp")
    @ApiOperation("获取当前考勤规则")
    public Result<RuleVO> getActiveRule() {
        log.info("获取考勤规则");
        return Result.success(ruleService.getActiveRule());
    }

    @PostMapping("/hr")
    @ApiOperation("添加考勤规则")
    public Result<String> saveRule(@RequestBody RuleDTO dto) {
        log.info("添加考勤规则:{}",dto);
        ruleService.saveRule(dto);
        return Result.success("添加成功");
    }

    @DeleteMapping("/hr/{id}")
    @ApiOperation("删除考勤规则")
    public Result<String> removeRule(@PathVariable Long id) {
        log.info("删除考勤规则:{}",id);
        ruleService.removeRule(id);
        return Result.success("删除成功");
    }

    @PutMapping("/hr")
    @ApiOperation("修改考勤规则")
    public Result<String> updateRule(@RequestBody RuleDTO dto) {
        log.info("修改考勤规则:{}",dto);
        ruleService.updateRule(dto);
        return Result.success("修改成功");
    }

    @PutMapping("/hr/status/{id}")
    @ApiOperation("修改考勤规则状态")
    public Result<String> enableRule(@PathVariable Long id) {
        log.info("修改考勤规则状态:{}",id);
        ruleService.enableRule(id);
        return Result.success("修改成功");
    }

    @GetMapping("/hr/list")
    @ApiOperation("获取所有考勤规则")
    public Result<List<RuleVO>> listRule() {
        log.info("获取所有考勤规则");
        return Result.success(ruleService.listRule());
    }
}
