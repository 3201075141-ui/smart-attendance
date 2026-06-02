package com.qingyi.smartattendance.utils;

import com.qingyi.smartattendance.config.JwtAuthenticationFilter.UserDetailInfo;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(SecurityUtil.class);

    /**
     * 获取当前登录用户信息
     */
    public static UserDetailInfo getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() != null) {
            // 重要：先判断类型，如果是 UserDetailInfo 则直接转换
            Object principal = authentication.getPrincipal();
            if (principal instanceof UserDetailInfo) {
                return (UserDetailInfo) principal;
            }
            // 如果不是，可能是其他类型的principal（比如String），需要处理
            logger.warn("Principal类型不匹配: " + principal.getClass().getName());
        }
        return null;
    }

    /**
     * 获取当前登录用户ID
     */
    public static Long getCurrentUserId() {
        UserDetailInfo user = getCurrentUser();
        return user != null ? user.getUserId() : null;
    }

    /**
     * 获取当前登录用户名
     */
    public static String getCurrentUsername() {
        UserDetailInfo user = getCurrentUser();
        return user != null ? user.getUsername() : null;
    }

    /**
     * 获取当前用户角色
     */
    public static String getCurrentUserRole() {
        UserDetailInfo user = getCurrentUser();
        return user != null ? user.getRole() : null;
    }

    /**
     * 获取用户真实姓名
     */
    public static String getCurrentRealName() {
        UserDetailInfo user = getCurrentUser();
        return user != null ? user.getRealName() : null;
    }
    
    /**
     * 判断用户是否已认证
     */
    public static boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && 
               authentication.isAuthenticated() &&
               !(authentication.getPrincipal() instanceof String && 
                 "anonymousUser".equals(authentication.getPrincipal()));
    }
    
    /**
     * 检查当前用户是否有指定角色
     */
    public static boolean hasRole(String role) {
        String currentRole = getCurrentUserRole();
        return currentRole != null && currentRole.equals(role);
    }
    
    /**
     * 检查当前用户是否是员工
     */
    public static boolean isEmployee() {
        return hasRole("employee");
    }
    
    /**
     * 检查当前用户是否是领导
     */
    public static boolean isLeader() {
        return hasRole("leader");
    }
    
    /**
     * 检查当前用户是否是HR
     */
    public static boolean isHr() {
        return hasRole("hr");
    }
    
    /**
     * 安全获取用户ID，如果不存在则抛出异常（用于需要强制有用户ID的场景）
     */
    public static Long getRequiredUserId() {
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new RuntimeException("用户未登录或会话已过期");
        }
        return userId;
    }
}