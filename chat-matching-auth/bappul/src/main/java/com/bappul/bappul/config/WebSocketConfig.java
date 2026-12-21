package com.bappul.bappul.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final StompJwtChannelInterceptor stompJwtChannelInterceptor;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/sub");
        config.setApplicationDestinationPrefixes("/pub");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .addInterceptors(new HttpSessionHandshakeInterceptor() {

                    @Override
                    public boolean beforeHandshake(ServerHttpRequest request,
                                                   ServerHttpResponse response,
                                                   WebSocketHandler wsHandler,
                                                   Map<String, Object> attributes) throws Exception {

                        // ⚠️ 반드시 호출해야 함
                        boolean result = super.beforeHandshake(request, response, wsHandler, attributes);

                        String tokenValue = null;

                        // 1. Authorization 헤더 확인
                        List<String> authHeaders = request.getHeaders().get("Authorization");
                        if (authHeaders != null && !authHeaders.isEmpty()) {
                            String headerValue = authHeaders.get(0);
                            if (StringUtils.hasText(headerValue) && headerValue.startsWith("Bearer ")) {
                                tokenValue = headerValue;
                            }
                        }

                        // 2. passcode 헤더 확인
                        if (!StringUtils.hasText(tokenValue)) {
                            List<String> passcodeHeaders = request.getHeaders().get("passcode");
                            if (passcodeHeaders != null && !passcodeHeaders.isEmpty()) {
                                String headerValue = passcodeHeaders.get(0);
                                if (StringUtils.hasText(headerValue) && headerValue.startsWith("Bearer ")) {
                                    tokenValue = headerValue;
                                }
                            }
                        }

                        // 3. 쿼리 파라미터 확인: ?token=xxxx
                        if (!StringUtils.hasText(tokenValue)) {
                            String query = request.getURI().getQuery();
                            if (query != null && query.contains("token=")) {
                                String token = query.split("token=")[1].split("&")[0];
                                tokenValue = "Bearer " + token;
                            }
                        }

                        // 4. attributes에 최종 저장
                        if (StringUtils.hasText(tokenValue)) {
                            attributes.put("passcode", tokenValue);
                        }

                        return result;
                    }
                })
                .withSockJS();

    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(stompJwtChannelInterceptor);
    }
}