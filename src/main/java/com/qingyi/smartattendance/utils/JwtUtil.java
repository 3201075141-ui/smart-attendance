package com.qingyi.smartattendance.utils;

import com.qingyi.smartattendance.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtil {

    @Autowired
    private JwtProperties jwtProperties;

    private static final Logger logger = LoggerFactory.getLogger(JwtUtil.class);

    /**
     * 获取密钥
     */
    public SecretKey getSecretKey() {
        try {
            String secret = jwtProperties.getSecret();

            if (secret == null || secret.trim().isEmpty()) {
                throw new IllegalArgumentException("JWT secret is not configured!");
            }

            secret = secret.trim();
            byte[] keyBytes;

            // 检查是否是Base64编码
            if (isBase64(secret)) {
                keyBytes = Base64.getDecoder().decode(secret);
                logger.debug("Using Base64 encoded secret key");
            } else {
                keyBytes = secret.getBytes(StandardCharsets.UTF_8);
                logger.debug("Using plain text secret key");
            }

            // HS512需要至少64字节
            if (keyBytes.length < 64) {
                logger.warn("Secret key is too short ({} bytes), padding to 64 bytes", keyBytes.length);
                byte[] paddedKey = new byte[64];
                System.arraycopy(keyBytes, 0, paddedKey, 0, Math.min(keyBytes.length, 64));
                keyBytes = paddedKey;
            }

            return Keys.hmacShaKeyFor(keyBytes);
        } catch (Exception e) {
            logger.error("Failed to create secret key: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * 检查字符串是否是Base64编码
     */
    private boolean isBase64(String str) {
        if (str == null || str.trim().isEmpty()) {
            return false;
        }

        try {
            String trimmed = str.replaceAll("\\s+", "");
            Base64.getDecoder().decode(trimmed);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 生成JWT Token（带所有用户信息）- 主方法
     */
    public String generateToken(Long userId, String username, String role, String realName) {
        if (userId == null || username == null || role == null) {
            throw new IllegalArgumentException("User ID, username and role are required");
        }

        logger.info("正在生成Token - userId: {}, username: {}, realName: {}, role: {}", 
            userId, username, realName, role);

        // 构建claims
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);
        
        // 注意：这里realName可能为null或空，但还是要放入claims
        if (realName != null) {
            claims.put("realName", realName);
            logger.info("realName已放入Token: {}", realName);
        } else {
            claims.put("realName", "");
            logger.warn("realName为null，放入空字符串");
        }

        try {
            String token = Jwts.builder()
                    .setClaims(claims)  // 使用setClaims而不是单独设置
                    .setSubject(username)
                    .setIssuedAt(new Date())
                    .setExpiration(new Date(System.currentTimeMillis() + jwtProperties.getExpiration()))
                    .signWith(getSecretKey(), SignatureAlgorithm.HS512)
                    .compact();

            logger.info("Token生成成功，长度: {}", token.length());
            
            // 验证生成的Token是否能正确解析
            try {
                Map<String, Object> parsed = parseToken(token);
                logger.info("Token自验证成功，包含字段: {}", parsed.keySet());
                if (parsed.containsKey("realName")) {
                    Object realNameFromToken = parsed.get("realName");
                    logger.info("Token中的realName: {} (类型: {})", 
                        realNameFromToken, 
                        realNameFromToken != null ? realNameFromToken.getClass().getSimpleName() : "null");
                }
            } catch (Exception e) {
                logger.error("Token自验证失败: {}", e.getMessage());
            }

            return token;
        } catch (Exception e) {
            logger.error("生成Token失败: ", e);
            throw new RuntimeException("生成Token失败", e);
        }
    }

    /**
     * 生成JWT Token（向后兼容版本）
     */
    public String generateToken(Long userId, String username, String role) {
        logger.warn("使用旧的generateToken方法，realName将为空");
        return generateToken(userId, username, "", role);
    }

    /**
     * 解析JWT Token为Map（带详细日志）
     */
    public Map<String, Object> parseToken(String token) {
        logger.info("开始解析Token...");
        
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getSecretKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            logger.info("成功解析Claims，共{}个字段", claims.size());
            
            // 打印所有字段用于调试
            for (Map.Entry<String, Object> entry : claims.entrySet()) {
                logger.info("  Claim字段: {} = {} (类型: {})", 
                    entry.getKey(), 
                    entry.getValue(),
                    entry.getValue() != null ? entry.getValue().getClass().getSimpleName() : "null");
            }

            // 验证必要字段
            String username = claims.getSubject();
            Long userId = claims.get("userId", Long.class);
            String role = claims.get("role", String.class);

            if (username == null || userId == null || role == null) {
                throw new IllegalArgumentException("Token missing required claims");
            }

            Map<String, Object> result = new HashMap<>();
            result.put("userId", userId);
            result.put("username", username);
            result.put("role", role);

            // 获取realName
            if (claims.containsKey("realName")) {
                Object realNameObj = claims.get("realName");
                String realName = null;
                
                if (realNameObj != null) {
                    if (realNameObj instanceof String) {
                        realName = (String) realNameObj;
                    } else {
                        // 尝试转换
                        realName = realNameObj.toString();
                    }
                }
                
                result.put("realName", realName);
                logger.info("成功获取realName: {}", realName);
            } else {
                logger.warn("Token中没有realName字段！");
                result.put("realName", null);
            }

            logger.info("解析完成，结果: {}", result);
            return result;
        } catch (Exception e) {
            logger.error("解析Token失败: ", e);
            throw new RuntimeException("Invalid token: " + e.getMessage(), e);
        }
    }

    /**
     * 验证JWT Token是否有效
     */
    public boolean validateToken(String token) {
        try {
            logger.debug("验证Token...");
            Claims claims = getClaimsFromToken(token);

            // 检查过期时间
            boolean notExpired = claims.getExpiration().after(new Date());

            // 检查必要字段
            boolean hasRequiredFields = claims.getSubject() != null &&
                    claims.get("userId") != null &&
                    claims.get("role") != null;

            boolean isValid = notExpired && hasRequiredFields;
            logger.debug("Token验证结果: {}", isValid);
            return isValid;
        } catch (Exception e) {
            logger.debug("Token验证失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 获取Claims
     */
    public Claims getClaimsFromToken(String token) {
        logger.debug("获取Claims from Token");
        return Jwts.parserBuilder()
                .setSigningKey(getSecretKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 从Token中提取用户ID
     */
    public Long extractUserId(String token) {
        try {
            Map<String, Object> parsed = parseToken(token);
            return (Long) parsed.get("userId");
        } catch (Exception e) {
            logger.error("提取用户ID失败: ", e);
            return null;
        }
    }

    /**
     * 从Token中提取用户名
     */
    public String extractUsername(String token) {
        try {
            Map<String, Object> parsed = parseToken(token);
            return (String) parsed.get("username");
        } catch (Exception e) {
            logger.error("提取用户名失败: ", e);
            return null;
        }
    }

    /**
     * 从Token中提取角色
     */
    public String extractRole(String token) {
        try {
            Map<String, Object> parsed = parseToken(token);
            return (String) parsed.get("role");
        } catch (Exception e) {
            logger.error("提取角色失败: ", e);
            return null;
        }
    }

    /**
     * 从Token中提取真实姓名（带详细日志）
     */
    public String extractRealName(String token) {
        logger.info("开始提取realName from Token");
        try {
            Map<String, Object> parsed = parseToken(token);
            String realName = (String) parsed.get("realName");
            
            if (realName == null || realName.isEmpty()) {
                logger.warn("Token中没有realName或为空，返回用户名");
                return (String) parsed.get("username");
            }
            
            logger.info("成功提取realName: {}", realName);
            return realName;
        } catch (Exception e) {
            logger.error("提取真实姓名失败: ", e);
            return null;
        }
    }

    /**
     * 检查Token是否过期
     */
    public boolean isTokenExpired(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            boolean expired = claims.getExpiration().before(new Date());
            logger.debug("Token过期检查: {}", expired ? "已过期" : "未过期");
            return expired;
        } catch (Exception e) {
            logger.error("检查Token过期失败: ", e);
            return true; // 解析失败视为过期
        }
    }

    /**
     * 刷新Token
     */
    public String refreshToken(String oldToken) {
        logger.info("刷新Token");
        try {
            Map<String, Object> userInfo = parseToken(oldToken);

            Long userId = (Long) userInfo.get("userId");
            String username = (String) userInfo.get("username");
            String role = (String) userInfo.get("role");
            String realName = (String) userInfo.getOrDefault("realName", "");

            return generateToken(userId, username, realName, role);
        } catch (Exception e) {
            logger.error("刷新Token失败: ", e);
            throw new RuntimeException("刷新Token失败", e);
        }
    }

    /**
     * 调试方法：解码Token（不验证签名）
     */
    public String decodeTokenForDebug(String token) {
        logger.info("调试模式解码Token");
        try {
            // 分割JWT的三个部分
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return "Invalid JWT format";
            }

            // Base64解码payload
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            
            logger.info("Token Payload (Base64解码): {}", payload);
            return payload;
        } catch (Exception e) {
            logger.error("解码Token失败: ", e);
            return "Decode failed: " + e.getMessage();
        }
    }
}