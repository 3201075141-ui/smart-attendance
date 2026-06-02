package com.qingyi.smartattendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingyi.smartattendance.domain.po.Users;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<Users> {
}
