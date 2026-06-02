package com.qingyi.smartattendance.controller.api;

import com.qingyi.smartattendance.domain.dto.*;
import com.qingyi.smartattendance.domain.po.Users;
import com.qingyi.smartattendance.domain.result.PageResult;
import com.qingyi.smartattendance.domain.result.Result;
import com.qingyi.smartattendance.domain.vo.LoginVO;
import com.qingyi.smartattendance.domain.vo.UserVO;
import com.qingyi.smartattendance.service.IUserService;
import com.qingyi.smartattendance.utils.JwtUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/user")
@Api(tags = "员工管理")
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;
    private final JwtUtil jwtUtil;

    @ApiOperation("登录校验")
    @PostMapping("/auth/login")
    public Result<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        log.info("登录校验：{}", loginDTO);

        // 1. 调用Service进行登录验证
        Users user = userService.login(loginDTO);

        // 2. 生成JWT Token
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), user.getRealName());

        // 3. 构建用户信息VO
        LoginVO.UserInfo userInfo = new LoginVO.UserInfo(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getRealName()
        );
        // 5. 返回成功结果
        return Result.success(new LoginVO(200, token, userInfo));
    }

    @PostMapping("/auth/forget-password")
    @ApiOperation("忘记密码")
    public Result<String> forgetPassword(@RequestBody ForgetPasswordDTO dto) {
        log.info("忘记密码：{}", dto);
        userService.forgetPassword(dto);
         return Result.success("修改成功");
    }

    @PutMapping("/emp/password")
    @ApiOperation("修改密码")
    public Result<String> updatePassword(@RequestBody PasswordUpdateDTO dto) {
        log.info("修改密码：{}", dto);
        userService.updatePassword(dto);
        return Result.success("修改成功");
    }

    @GetMapping("/emp/info")
    @ApiOperation("获取个人信息")
    public Result<UserVO> getEmpInfo() {
        log.info("获取个人信息");
        return Result.success(userService.getUserInfo());
    }

    @PutMapping("/emp")
    @ApiOperation("修改个人信息")
    public Result<String> updateEmpInfoBySelf(@Validated @RequestBody UserUpdateDTO dto) {
        log.info("修改个人信息：{}", dto);
        userService.updateEmpInfoBySelf(dto);
        return Result.success("修改成功");
    }

    @PostMapping("/leader")
    @ApiOperation("获取部门员工信息")
    public Result<PageResult> getDepartmentUserInfo(@RequestBody UserPageDTO dto) {
        log.info("获取部门员工信息:{}",dto);
        return Result.success(userService.getDepartmentUserInfo(dto));
    }

    @PutMapping("/leader/status/{id}")
    @ApiOperation("修改员工状态")
    public Result<String> updateUserStatus(@PathVariable Long id) {
        log.info("修改员工状态:{}",id);
        userService.updateUserStatus(id);
        return Result.success("修改成功！");
    }

    @PostMapping("/hr/save")
    @ApiOperation("添加员工")
    public Result<String> saveUser(@RequestBody UserSaveDTO dto) {
        log.info("添加员工:{}",dto);
        userService.saveUser(dto);
        return Result.success("新增成功！");
    }

    @PostMapping("/hr")
    @ApiOperation("分页查询所有员工信息")
    public Result<PageResult> getAllUsersInfo(@RequestBody UserPageDTO dto) {
        log.info("分页查询所有员工信息:{}",dto);
        return Result.success(userService.getAllUserInfo(dto));
    }
}