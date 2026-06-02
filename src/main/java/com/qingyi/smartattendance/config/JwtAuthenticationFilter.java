package com.qingyi.smartattendance.config;

import com.qingyi.smartattendance.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final AntPathMatcher pathMatcher = new AntPathMatcher();

    private static final List<String> WHITE_LIST_PATTERNS = Arrays.asList(
            "/api/test/**",
            "/api/user/auth/login",
            "/api/user/auth/forget-password",
            "/doc.html",
            "/doc.html/**",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/webjars/**",
            "/swagger-resources/**",
            "/v2/api-docs/**",
            "/v3/api-docs/**",
            "/ws/**"
    );

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String uri = request.getRequestURI();

        for (String pattern : WHITE_LIST_PATTERNS) {
            if (pathMatcher.match(pattern, uri)) {
                logger.debug("跳过JWT过滤器 - 白名单路径: {}", uri);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        try {
            String token = getTokenFromRequest(request);

            if (token != null) {
                logger.debug("接收到Token: {}", token.substring(0, Math.min(20, token.length())) + "...");

                try {
                    if (jwtUtil.validateToken(token)) {
                        Claims claims = jwtUtil.getClaimsFromToken(token);

                        String username = claims.getSubject();
                        Long userId = claims.get("userId", Long.class);
                        String role = claims.get("role", String.class);
                        String realName = claims.get("realName", String.class);

                        logger.debug("Token验证成功 - userId: {}, username: {}, role: {}",
                                userId, username, role);

                        // 创建权限列表 - 重要：使用小写角色名
                        List<GrantedAuthority> authorities = new ArrayList<>();
                        String roleLower = null;
                        if (role != null && !role.isEmpty()) {
                            // 统一使用小写
                            roleLower = role.toLowerCase();
                            authorities.add(new SimpleGrantedAuthority("ROLE_" + roleLower));
                        }

                        // 创建用户信息对象
                        UserDetailInfo userDetailInfo = new UserDetailInfo();
                        userDetailInfo.setUserId(userId);
                        userDetailInfo.setUsername(username);
                        userDetailInfo.setRealName(realName);
                        userDetailInfo.setRole(role != null ? role.toLowerCase() : null); // 统一小写

                        // 创建认证对象
                        Authentication authentication = new UsernamePasswordAuthenticationToken(
                                userDetailInfo,
                                null,
                                authorities
                        );

                        SecurityContextHolder.getContext().setAuthentication(authentication);

                        logger.debug("认证设置成功 - userId: {}, role: {}, authorities: {}",
                                userId, roleLower, authorities);
                    } else {
                        // token无效（包括过期）
                        logger.warn("Token验证失败，可能是过期或无效");
                        sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Token已过期或无效，请重新登录");
                        return;  // 重要：直接返回，不再继续执行
                    }
                } catch (ExpiredJwtException e) {
                    // 专门捕获token过期异常
                    logger.warn("Token已过期: {}", e.getMessage());
                    sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Token已过期，请重新登录");
                    return;  // 重要：直接返回，不再继续执行
                } catch (Exception e) {
                    // 其他token解析异常
                    logger.error("Token验证异常: ", e);
                    sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Token无效");
                    return;  // 重要：直接返回，不再继续执行
                }
            } else {
                logger.debug("请求中没有Token");
            }
        } catch (Exception e) {
            logger.error("JWT认证失败: ", e);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 发送错误响应
     */
    private void sendErrorResponse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(String.format("{\"code\":%d,\"message\":\"%s\"}", status, message));
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    @Data
    public static class UserDetailInfo {
        private Long userId;
        private String username;
        private String realName;
        private String role; // 存储小写角色名
    }
}