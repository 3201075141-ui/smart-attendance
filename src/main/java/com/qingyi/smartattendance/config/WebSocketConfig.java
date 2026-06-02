package com.qingyi.smartattendance.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final WebSocketNotificationHandler webSocketNotificationHandler;
    private final JwtWebSocketInterceptor jwtWebSocketInterceptor;

    public WebSocketConfig(WebSocketNotificationHandler webSocketNotificationHandler, JwtWebSocketInterceptor jwtWebSocketInterceptor) {
        this.webSocketNotificationHandler = webSocketNotificationHandler;
        this.jwtWebSocketInterceptor = jwtWebSocketInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(webSocketNotificationHandler, "/ws/notifications")
                .setAllowedOrigins("*")
                .addInterceptors(jwtWebSocketInterceptor);
    }
}
