package com.qingyi.smartattendance.service.Impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.qingyi.smartattendance.domain.dto.RuleDTO;
import com.qingyi.smartattendance.domain.po.AttendanceRules;
import com.qingyi.smartattendance.domain.vo.RuleVO;
import com.qingyi.smartattendance.common.exception.CommonException;
import com.qingyi.smartattendance.common.exception.RuleException;
import com.qingyi.smartattendance.mapper.RuleMapper;
import com.qingyi.smartattendance.service.IRuleService;
import com.qingyi.smartattendance.utils.MyBeanUtil;
import com.qingyi.smartattendance.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RuleServiceImpl extends ServiceImpl<RuleMapper, AttendanceRules> implements IRuleService {

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    @Cacheable(value = "active_rule",key = "'active'")
    public RuleVO getActiveRule() {
        LambdaQueryWrapper<AttendanceRules> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttendanceRules::getStatus, 1);
        AttendanceRules rule = getOne(wrapper);
        if (rule == null) {
            wrapper.eq(AttendanceRules::getRuleName, "default");
            rule = getOne(wrapper);
            rule.setStatus(1);
            updateById(rule);
        }
        RuleVO vo = new RuleVO();
        MyBeanUtil.copyNonNullProperties(rule, vo);
        return vo;
    }

    // 新建考勤规则
    @Override
    public void saveRule(RuleDTO dto) {
        if (dto.getRuleName() == null || dto.getRuleName().isEmpty()) {
            throw new CommonException.ParamIsEmptyException();
        }
        if (dto.getWorkStartTime() == null) {
            throw new CommonException.ParamIsEmptyException();
        }
        if (dto.getWorkEndTime() == null) {
            throw new CommonException.ParamIsEmptyException();
        }
        if (dto.getToleranceMinutes() == null) {
            throw new CommonException.ParamIsEmptyException();
        }
        if (dto.getToleranceMinutes() < 0) {
            throw new CommonException.ParamErrorException("toleranceMinutes");
        }
        if (dto.getWorkStartTime().isAfter(dto.getWorkEndTime())) {
            throw new CommonException.ParamErrorException("workStartTime、workEndTime");
        }
        LambdaQueryWrapper<AttendanceRules> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AttendanceRules::getRuleName, dto.getRuleName());
        if (getOne( wrapper) != null) {
            throw new CommonException.ParamErrorException("ruleName");
        }
        AttendanceRules rule = new AttendanceRules();
        MyBeanUtil.copyNonNullProperties(dto, rule);
        rule.setCreatedBy(SecurityUtil.getCurrentUserId());
        rule.setCreateTime(LocalDateTime.now());
        rule.setUpdateTime(LocalDateTime.now());
        save( rule);
    }

    // 删除考勤规则
    @Override
    public void removeRule(Long id) {
        AttendanceRules rule = getById(id);
        if (rule == null) {
            throw new RuleException.RuleNotExistException(id);
        }
        if (rule.getStatus() != 0) {
            throw new RuleException.RuleStatusException();
        }
        removeById(id);
    }

    // 更新考勤规则
    @Override
    public void updateRule(RuleDTO dto) {
        AttendanceRules rule = getById(dto.getId());
        if (rule == null) {
            throw new RuleException.RuleNotExistException(dto.getId());
        }

        if (rule.getStatus() != 0) {
            throw new RuleException.RuleStatusException();
        }

        if (dto.getRuleName() != null && !dto.getRuleName().isEmpty()) {
            LambdaQueryWrapper<AttendanceRules> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AttendanceRules::getRuleName, dto.getRuleName())
                    .ne(AttendanceRules::getId, dto.getId());
            if (getOne(wrapper) != null) {
                throw new CommonException.ParamErrorException("ruleName");
            }
        }
        if (dto.getWorkStartTime() != null && dto.getWorkEndTime() == null) {
            if (dto.getWorkStartTime().isAfter(rule.getWorkEndTime())) {
                throw new CommonException.ParamErrorException("workStartTime");
            }
        }
        if (dto.getWorkStartTime() == null && dto.getWorkEndTime() != null) {
            if (rule.getWorkStartTime().isAfter(dto.getWorkEndTime())) {
                throw new CommonException.ParamErrorException("workEndTime");
            }
        }
        if (dto.getWorkStartTime() != null && dto.getWorkEndTime() != null) {
            if (dto.getWorkStartTime().isAfter(dto.getWorkEndTime())) {
                throw new CommonException.ParamErrorException("workStartTime、workEndTime");
            }
        }
        if (dto.getToleranceMinutes() != null && dto.getToleranceMinutes() < 0) {
            throw new CommonException.ParamErrorException("toleranceMinutes");
        }
        MyBeanUtil.copyNonNullProperties(dto, rule);
        rule.setUpdateTime(LocalDateTime.now());
        updateById(rule);
    }

    // 更新考勤规则状态
    @Override
    @Transactional
    public void enableRule(Long id) {
        AttendanceRules rule = getById(id);
        if (rule == null) {
            throw new RuleException.RuleNotExistException(id);
        }
        LambdaUpdateWrapper<AttendanceRules> newUpdateWrapper = new LambdaUpdateWrapper<>();
        LambdaUpdateWrapper<AttendanceRules> oldUpdateWrapper = new LambdaUpdateWrapper<>();
        newUpdateWrapper.eq(AttendanceRules::getId, id);
        if (rule.getStatus().equals(0)) {
            newUpdateWrapper.set(AttendanceRules::getStatus, 1)
                    .set(AttendanceRules::getUpdateTime, LocalDateTime.now());
            oldUpdateWrapper.eq(AttendanceRules::getStatus, 1)
                    .set(AttendanceRules::getStatus, 0)
                    .set(AttendanceRules::getUpdateTime, LocalDateTime.now());
            redisTemplate.delete("active_rule::active");
        }  else {
            return;
        }
        update(newUpdateWrapper);
        update(oldUpdateWrapper);
    }

    // 查询考勤规则
    @Override
    public List<RuleVO> listRule() {
        List<AttendanceRules> rules = list();
        // 3. 收集为列表
        return rules.stream()
                .sorted(Comparator
                        .comparing((AttendanceRules r) -> !r.getStatus().equals(1))
                        .thenComparing(AttendanceRules::getUpdateTime, Comparator.reverseOrder()))
                .map(this::convertToVO)
                // 3. 收集为列表
                .collect(Collectors.toList());
    }

    private RuleVO convertToVO(AttendanceRules attendanceRules) {
        RuleVO vo = new RuleVO();
        MyBeanUtil.copyNonNullProperties(attendanceRules, vo);
        return vo;
    }
}
