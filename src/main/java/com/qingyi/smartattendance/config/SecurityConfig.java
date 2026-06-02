package com.qingyi.smartattendance.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        http
                // 配置CORS
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // 禁用CSRF
                .csrf(csrf -> csrf.disable())

                // 授权配置
                .authorizeHttpRequests(authz -> authz
                        .antMatchers(
                                // WebSocket
                                "/ws/**",
                                // 认证接口
                                "/api/user/auth/login",
                                "/api/user/auth/forget-password",
                                //手动调用测试
                                "/api/test/**",

                                // ========== Knife4j/Swagger 相关路径 ==========
                                "/doc.html",                     // Knife4j主页面
                                "/doc.html/**",                  // Knife4j所有子路径
                                "/webjars/**",                   // WebJars资源
                                "/webjars/**/**",                // WebJars多层路径
                                "/swagger-resources",            // Swagger资源
                                "/swagger-resources/**",         // Swagger资源所有路径
                                "/v2/api-docs",                  // Swagger v2 API文档
                                "/v2/api-docs/**",               // Swagger v2 API文档分组
                                "/v3/api-docs",                  // Swagger v3 API文档
                                "/v3/api-docs/**",               // Swagger v3 API文档分组
                                "/swagger-ui.html",              // Swagger UI
                                "/swagger-ui.html/**",           // Swagger UI所有路径
                                "/swagger-ui/**",                // Swagger UI资源
                                "/swagger-ui/**/**",             // Swagger UI多层路径
                                "/swagger-ui/index.html",        // Swagger UI索引页
                                "/swagger/**",                   // Swagger资源
                                "/swagger/**/**",                // Swagger多层路径

                                // Knife4j特定路径
                                "/api-docs",                     // API文档
                                "/api-docs/**",                  // API文档所有路径
                                "/api-docs-ext",                 // API文档扩展
                                "/api-docs-ext/**",              // API文档扩展所有路径

                                // 静态资源
                                "/favicon.ico",
                                "/error",
                                "/error/**",

                                // 健康检查
                                "/actuator/health",
                                "/actuator/info"
                        ).permitAll()

                        // ========== 考勤模块 ==========
                        // 员工考勤接口 - 员工、领导、HR、Admin都可以访问
                        .antMatchers(HttpMethod.GET, "/api/attendance/emp/**").hasAnyRole("employee", "leader", "hr", "admin")
                        .antMatchers(HttpMethod.POST, "/api/attendance/emp/**").hasAnyRole("employee", "leader", "hr", "admin")

                        // 领导考勤接口 - 领导、HR可以访问
                        .antMatchers("/api/attendance/leader/**").hasAnyRole("leader", "hr")

                        // HR考勤接口 - 只有HR可以访问
                        .antMatchers("/api/attendance/hr/**").hasRole("hr")

                        // ========== 日历模块 ==========
                        // 员工日历接口 - 员工、领导、HR、Admin都可以访问
                        .antMatchers(HttpMethod.GET, "/api/calendar/emp/**").hasAnyRole("employee", "leader", "hr", "admin")

                        // HR日历接口 - 只有HR可以访问
                        .antMatchers("/api/calendar/hr/**").hasRole("hr")

                        // ========== 请假模块 ==========
                        // 员工请假接口 - 员工、领导、HR、Admin都可以访问
                        .antMatchers(HttpMethod.GET, "/api/leave/emp/**").hasAnyRole("employee", "leader", "hr", "admin")
                        .antMatchers(HttpMethod.POST, "/api/leave/emp").hasAnyRole("employee", "leader", "hr", "admin")
                        .antMatchers(HttpMethod.PUT, "/api/leave/emp/**").hasAnyRole("employee", "leader", "hr", "admin")
                        .antMatchers(HttpMethod.DELETE, "/api/leave/emp/**").hasAnyRole("employee", "leader", "hr", "admin")

                        // 请假审批接口 - 领导、HR可以访问
                        .antMatchers(HttpMethod.PUT, "/api/leave/approval").hasAnyRole("leader", "hr")

                        // 领导请假接口 - 领导、HR可以访问
                        .antMatchers("/api/leave/leader/**").hasAnyRole("leader", "hr")

                        // HR请假接口 - 只有HR可以访问
                        .antMatchers("/api/leave/hr/**").hasRole("hr")

                        // ========== 规则管理 ==========
                        // 考勤规则接口 - 只有HR可以访问
                        .antMatchers("/api/rule/hr/**").hasRole("hr")

                        // ========== 用户管理 ==========
                        // 员工个人接口 - 员工、领导、HR、Admin都可以访问
                        .antMatchers(HttpMethod.GET, "/api/user/emp/**").hasAnyRole("employee", "leader", "hr", "admin")
                        .antMatchers(HttpMethod.PUT, "/api/user/emp/**").hasAnyRole("employee", "leader", "hr", "admin")
                        .antMatchers(HttpMethod.POST, "/api/user/emp/password").hasAnyRole("employee", "leader", "hr", "admin")

                        // 领导用户接口 - 领导、HR可以访问
                        .antMatchers("/api/user/leader/**").hasAnyRole("leader", "hr")

                        // HR用户接口 - 只有HR可以访问
                        .antMatchers("/api/user/hr/**").hasRole("hr")

                        // 其他所有请求都需要认证
                        .anyRequest().authenticated()
                )

                // 设置为无状态会话
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // 添加JWT过滤器
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 允许的源 - 生产环境应该配置具体的域名
        configuration.setAllowedOriginPatterns(List.of("*"));

        // 允许的HTTP方法
        configuration.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD"
        ));

        // 允许的请求头
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Requested-With",
                "Accept",
                "Origin",
                "Access-Control-Request-Method",
                "Access-Control-Request-Headers"
        ));

        // 暴露的响应头
        configuration.setExposedHeaders(Arrays.asList(
                "Access-Control-Allow-Origin",
                "Access-Control-Allow-Credentials",
                "Authorization"
        ));

        // 允许凭证（cookies、HTTP认证等）
        configuration.setAllowCredentials(true);

        // 预检请求的缓存时间（秒）
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}