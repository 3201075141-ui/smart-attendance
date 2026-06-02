package com.qingyi.smartattendance.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.qingyi.smartattendance.domain.dto.*;
import com.qingyi.smartattendance.domain.po.Users;
import com.qingyi.smartattendance.domain.result.PageResult;
import com.qingyi.smartattendance.domain.vo.UserVO;

public interface IUserService extends IService<Users> {
    Users login(LoginDTO loginDTO);

    void updatePassword(PasswordUpdateDTO dto);

    void forgetPassword(ForgetPasswordDTO dto);

    UserVO getUserInfo();

    void updateEmpInfoBySelf(UserUpdateDTO dto);

    PageResult getDepartmentUserInfo(UserPageDTO dto);

    void saveUser(UserSaveDTO dto);

    PageResult getAllUserInfo(UserPageDTO dto);

    void updateUserStatus(Long id);

    void setStatusLeave(Long id);

    void setStatusActive(Long id);

    void setStatusResumed(Long id);
}
