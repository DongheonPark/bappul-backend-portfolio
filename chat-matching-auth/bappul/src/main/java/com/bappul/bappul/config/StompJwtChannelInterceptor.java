package com.bappul.bappul.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class StompJwtChannelInterceptor implements ChannelInterceptor {

    private final JwtStompAuthenticator jwtStompAuthenticator;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {

            log.info("[WS AUTH] STOMP CONNECT received");

            String auth = null;

            // 1. Session Attributes에서 passcode 확인 (SockJS용)
            Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
            if (sessionAttributes != null) {
                Object authFromSession = sessionAttributes.get("passcode");
                if (authFromSession instanceof String) {
                    auth = (String) authFromSession;
                }
            }

            // 2. Native Header 확인
            if (!StringUtils.hasText(auth)) {
                auth = accessor.getFirstNativeHeader("Authorization");
            }
            if (!StringUtils.hasText(auth)) {
                auth = accessor.getFirstNativeHeader("passcode");
            }

            log.info("[WS AUTH] Authentication header (raw) = {}", auth);

            Authentication authentication = null;

            try {
                if (StringUtils.hasText(auth) && auth.startsWith("Bearer ")) {
                    authentication = jwtStompAuthenticator.getAuthentication(auth);
                } else {
                    log.warn("[WS AUTH] Missing or malformed authentication header");
                }
            } catch (Exception e) {
                log.error("[WS AUTH] Authentication failed (exception): {}", e.getMessage());
            }

            if (authentication != null) {
                // [핵심 수정] 1. WebSocket Principal 설정
                accessor.setUser(authentication);

                // [핵심 수정] 2. Session Attributes에 인증 객체 백업 (SEND 요청 시 꺼내 쓰기 위함)
                if (sessionAttributes != null) {
                    sessionAttributes.put("WS_AUTH_PRINCIPAL", authentication);
                }

                log.info("[WS AUTH] STOMP user authenticated = {}", authentication.getName());
            } else {
                log.warn("[WS AUTH] Authentication failed — user not authenticated");
            }
        }

        return message;
    }
}