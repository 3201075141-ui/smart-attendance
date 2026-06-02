    package com.qingyi.smartattendance.service.Impl;


    import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
    import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
    import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
    import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
    import com.qingyi.smartattendance.common.constants.LeaveConstants;
    import com.qingyi.smartattendance.common.constants.UserConstants;
    import com.qingyi.smartattendance.domain.dto.*;
    import com.qingyi.smartattendance.domain.po.LeaveApplications;
    import com.qingyi.smartattendance.domain.po.Users;
    import com.qingyi.smartattendance.domain.result.PageResult;
    import com.qingyi.smartattendance.domain.vo.UserVO;
    import com.qingyi.smartattendance.common.exception.UserException;
    import com.qingyi.smartattendance.mapper.UserMapper;
    import com.qingyi.smartattendance.service.ILeaveService;
    import com.qingyi.smartattendance.service.IUserService;
    import com.qingyi.smartattendance.utils.MyBeanUtil;
    import com.qingyi.smartattendance.utils.SecurityUtil;
    import org.springframework.beans.factory.annotation.Autowired;
    import org.springframework.beans.factory.annotation.Value;
    import org.springframework.context.annotation.Lazy;
    import org.springframework.security.crypto.password.PasswordEncoder;
    import org.springframework.stereotype.Service;
    import org.springframework.transaction.annotation.Transactional;

    import java.time.LocalDateTime;
    import java.util.List;
    import java.util.Objects;
    import java.util.stream.Collectors;

    @Service
    public class UserServiceImpl extends ServiceImpl<UserMapper, Users> implements IUserService {

        @Autowired
        private PasswordEncoder passwordEncoder;
        @Lazy //解决循环依赖问题
        @Autowired
        private ILeaveService leaveService;

        @Value("${app.default.hr.id}")  // 默认值2
        private Long defaultHrId;

        // 登录校验
        @Override
        public Users login(LoginDTO loginDTO) {
            LambdaQueryWrapper<Users> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Users::getUsername, loginDTO.getUsername());
            Users user = getOne(queryWrapper);
            if (user == null) {
                throw new UserException.UserNotExistException(loginDTO.getUsername());
            }
            if (!passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
                throw new UserException.PasswordErrorException();
            }
            return user;
        }

        // 修改密码
        @Override
        public void updatePassword(PasswordUpdateDTO dto) {
            if (dto.getOldPassword().equals(dto.getNewPassword())) {
                throw new UserException.PasswordUpdateErrorException("新旧密码相同");
            }
            if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
                throw new UserException.PasswordUpdateErrorException("新密码与验证密码不同");
            }
            Users user = getById(SecurityUtil.getCurrentUserId());
            if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
                throw new UserException.PasswordUpdateErrorException("旧密码错误");
            }
            LambdaUpdateWrapper<Users> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(Users::getId, SecurityUtil.getCurrentUserId());
            wrapper.set(Users::getPassword, passwordEncoder.encode(dto.getNewPassword()));
            update(wrapper);
        }

        // 忘记密码
        @Override
        public void forgetPassword(ForgetPasswordDTO dto) {
            if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
                throw new UserException.PasswordUpdateErrorException("新密码与验证密码不同");
            }
            LambdaQueryWrapper< Users> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Users::getUsername, dto.getUsername());
            Users user = getOne(queryWrapper);
            if (user == null) {
                throw new UserException.UserNotExistException(dto.getUsername());
            }
            if (!user.getPhone().equals(dto.getPhone())) {
                throw new UserException.PasswordProtectionException();
            }
            LambdaUpdateWrapper< Users> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Users::getUsername, dto.getUsername())
                    .set(Users::getPassword, passwordEncoder.encode(dto.getNewPassword()));
            update(updateWrapper);
        }

        // 获取员工信息
        @Override
        public UserVO getUserInfo() {
            Users user = getById(SecurityUtil.getCurrentUserId());
            UserVO vo = new UserVO();
            MyBeanUtil.copyNonNullProperties(user, vo);
            return vo;
        }

        // 修改个人信息
        @Override
        public void updateEmpInfoBySelf(UserUpdateDTO dto) {
            // 判断id是否一致
            if (!Objects.equals(dto.getId(), SecurityUtil.getCurrentUserId())) {
                throw new UserException.NotCurrentUserException();
            }

            LambdaUpdateWrapper<Users> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Users::getId, dto.getId());
            if (dto.getUsername() != null && !dto.getUsername().isEmpty()) {
                LambdaQueryWrapper<Users> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(Users::getUsername, dto.getUsername())
                        .ne(Users::getId, dto.getId());
                if (count(queryWrapper) > 0) {
                    throw new UserException.UserIsExistException(dto.getUsername());
                }
                updateWrapper.set(Users::getUsername, dto.getUsername());
            }
            if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
                updateWrapper.set(Users::getRealName, dto.getRealName());
            }
            if (dto.getEmail() != null && !dto.getEmail().isEmpty()) {
                LambdaQueryWrapper<Users> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(Users::getEmail, dto.getEmail())
                        .ne(Users::getId, dto.getId());
                if (count(queryWrapper) > 0) {
                    throw new UserException.UserIsExistException(dto.getEmail());
                }
                updateWrapper.set(Users::getEmail, dto.getEmail());
            }
            if (dto.getPhone() != null && !dto.getPhone().isEmpty()) {
                LambdaQueryWrapper<Users> queryWrapper = new LambdaQueryWrapper<>();
                queryWrapper.eq(Users::getPhone, dto.getPhone())
                        .ne(Users::getId, dto.getId());
                if (count(queryWrapper) > 0) {
                    throw new UserException.UserIsExistException(dto.getPhone());
                }
                updateWrapper.set(Users::getPhone, dto.getPhone());
            }
            updateWrapper.set(Users::getUpdateTime, LocalDateTime.now());
            update( updateWrapper);
        }

        // 分页查询部门员工信息
        @Override
        public PageResult getDepartmentUserInfo(UserPageDTO dto) {
            if (dto.getPageNum() == null) {
                dto.setPageNum(1);
            }
            if (dto.getPageSize() == null) {
                dto.setPageSize(5);
            }
            Users user = getById(SecurityUtil.getCurrentUserId());
            // 1. 创建分页对象
            Page<Users> page = new Page<>(dto.getPageNum(), dto.getPageSize());
            // 2. 创建查询条件
            LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Users::getDepartment, user.getDepartment());
            if (dto.getStatus() != null) {
                wrapper.eq(Users::getStatus, dto.getStatus());
            }
            if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
                wrapper.like(Users::getRealName, dto.getRealName());
            }
            // 3. 执行分页查询
            Page<Users> entityPage = this.page(page, wrapper);
            // 4. 将实体列表转换为VO列表
            List<UserVO> voList = entityPage.getRecords().stream()
                    .map(this::convertToVO)
                    .collect(Collectors.toList());
            // 5. 返回PageResult
            return new PageResult(entityPage.getTotal(), voList);
        }
        // 修改用户状态
        @Override
        @Transactional
        public void updateUserStatus(Long id) {
            Users leader = getById(SecurityUtil.getCurrentUserId());
            if (!leader.getStatus().equals(UserConstants.ACTIVE)) {
                throw new UserException.UserStatusException();
            }

            Users user = getById(id);
            if (user == null) {
                throw new UserException.UserNotExistException( id);
            }
            if (!user.getDirectLeaderId().equals(SecurityUtil.getCurrentUserId())) {
                throw new UserException.NotCurrentUserLeaderException();
            }
            LambdaUpdateWrapper<Users> userWrapper = new LambdaUpdateWrapper<>();
            userWrapper.eq(Users::getId, id);
            if (user.getStatus().equals(UserConstants.ACTIVE)) {
                userWrapper.set(Users::getStatus, UserConstants.INACTIVE);

                LambdaUpdateWrapper<LeaveApplications> leaveWrapper = new LambdaUpdateWrapper<>();
                leaveWrapper.eq(LeaveApplications::getUserId, id)
                        .in(LeaveApplications::getStatus, LeaveConstants.APPROVED,LeaveConstants.PENDING)
                        .set(LeaveApplications::getStatus, LeaveConstants.CANCELED)
                        .set(LeaveApplications::getUpdateTime, LocalDateTime.now());
                leaveService.update(leaveWrapper);
                leaveWrapper = new LambdaUpdateWrapper<>();
                leaveWrapper.eq(LeaveApplications::getUserId, id)
                        .eq(LeaveApplications::getStatus, LeaveConstants.ACTIVE)
                        .set(LeaveApplications::getStatus, LeaveConstants.COMPLETE)
                        .set(LeaveApplications::getEndTime, LocalDateTime.now())
                        .set(LeaveApplications::getUpdateTime, LocalDateTime.now());
                leaveService.update(leaveWrapper);
            } else if (user.getStatus().equals(UserConstants.INACTIVE)) {
                userWrapper.set(Users::getStatus, UserConstants.ACTIVE);
            } else {
                throw new UserException.UserStatusException(user.getStatus());
            }
            userWrapper.set(Users::getUpdateTime, LocalDateTime.now());
            update(userWrapper);
        }

        // 设置员工请假
        @Override
        public void setStatusLeave(Long id) {
            Users user = getById(id);
            if (user == null) {
                throw new UserException.UserNotExistException(id);
            }
            if (user.getStatus().equals(UserConstants.LEAVE)) {
                return;
            }
            if (!user.getStatus().equals(UserConstants.ACTIVE)) {
                throw new UserException.UserStatusException();
            }
            LambdaUpdateWrapper<Users> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Users::getId, id)
                    .set(Users::getStatus, UserConstants.LEAVE)
                    .set(Users::getUpdateTime, LocalDateTime.now());
            update(updateWrapper);
        }

        // 设置员工活跃
        @Override
        public void setStatusActive(Long id) {
            Users user = getById(id);
            if (user == null) {
                throw new UserException.UserNotExistException(id);
            }
            if (!user.getStatus().equals(UserConstants.WORK_RESUMED)) {
                throw new UserException.UserStatusException();
            }
            LambdaUpdateWrapper<Users> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Users::getId, id)
                    .set(Users::getStatus, UserConstants.ACTIVE)
                    .set(Users::getUpdateTime, LocalDateTime.now());
            update(updateWrapper);
        }

        // 设置员工复工
        @Override
        public void setStatusResumed(Long id) {
            Users user = getById(id);
            if (user == null) {
                throw new UserException.UserNotExistException(id);
            }
            if (!user.getStatus().equals(UserConstants.LEAVE)) {
                throw new UserException.UserStatusException();
            }
            LambdaUpdateWrapper<Users> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Users::getId, id)
                    .set(Users::getStatus, UserConstants.WORK_RESUMED)
                    .set(Users::getUpdateTime, LocalDateTime.now());
            update(updateWrapper);
        }

        // 新建用户
        @Override
        public void saveUser(UserSaveDTO dto) {
            LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Users::getUsername,dto.getUsername())
                    .or()
                    .eq(Users::getEmail,dto.getEmail())
                    .or()
                    .eq(Users::getPhone,dto.getPhone());
            if (getOne(wrapper) != null) {
                throw new UserException.UserIsExistException();
            }
            Users user = new Users();
            MyBeanUtil.copyNonNullProperties(dto,user);
            //处理特殊字段：领导id,假设若当前员工表中不存在该部门，则该用户为该部门的领导，否则为该部门员工
            wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Users::getDepartment,dto.getDepartment())
                    .eq(Users::getRole,UserConstants.USER_ROLE_LEADER);
            Users leader = getOne(wrapper);
            if (leader == null) {
                user.setRole(UserConstants.USER_ROLE_LEADER);
                user.setDirectLeaderId(defaultHrId);
            } else {
                user.setDirectLeaderId(leader.getId());
                user.setRole(UserConstants.USER_ROLE_EMP);
            }
            user.setCreateTime(LocalDateTime.now());
            user.setUpdateTime(LocalDateTime.now());
            save(user);
        }

        // 获取所有用户信息
        @Override
        public PageResult getAllUserInfo(UserPageDTO dto) {
            if (dto.getPageNum() == null) {
                dto.setPageNum(1);
            }
            if (dto.getPageSize() == null) {
                dto.setPageSize(5);
            }
            // 1. 创建分页对象
            Page<Users> page = new Page<>(dto.getPageNum(), dto.getPageSize());
            // 2. 创建查询条件
            LambdaQueryWrapper<Users> wrapper = new LambdaQueryWrapper<>();
            if (dto.getRealName() != null && !dto.getRealName().isEmpty()) {
                wrapper.like(Users::getRealName, dto.getRealName());
            }
            if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
                wrapper.eq(Users::getStatus, dto.getStatus());
            }
            if (dto.getDepartment() != null && !dto.getDepartment().isEmpty()) {
                wrapper.eq(Users::getDepartment, dto.getDepartment());
            }
            if (dto.getRole() != null && !dto.getRole().isEmpty()) {
                wrapper.eq(Users::getRole, dto.getRole());
            }
            wrapper.orderByDesc(Users::getUpdateTime);
            // 3. 执行分页查询
            Page<Users> entityPage = this.page(page, wrapper);
            // 4. 将实体列表转换为VO列表
            List<UserVO> voList = entityPage.getRecords().stream()
                    .map(this::convertToVO)
                    .collect(Collectors.toList());
            // 5. 返回PageResult
            return new PageResult(entityPage.getTotal(), voList);
        }

        private UserVO convertToVO(Users users) {
            UserVO vo = new UserVO();
            MyBeanUtil.copyNonNullProperties(users, vo);
            return vo;
        }
    }
