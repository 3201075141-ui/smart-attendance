package com.qingyi.smartattendance.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.qingyi.smartattendance.domain.dto.RuleDTO;
import com.qingyi.smartattendance.domain.po.AttendanceRules;
import com.qingyi.smartattendance.domain.vo.RuleVO;

import java.util.List;

public interface IRuleService extends IService<AttendanceRules> {
    RuleVO getActiveRule();

    void saveRule(RuleDTO dto);

    void removeRule(Long id);

    void updateRule(RuleDTO dto);

    void enableRule(Long id);

    List<RuleVO> listRule();
}
