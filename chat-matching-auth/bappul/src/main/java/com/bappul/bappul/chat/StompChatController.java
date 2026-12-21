package com.bappul.bappul.chat;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import jakarta.validation.Valid;
import com.bappul.bappul.user.UserService;
import java.security.Principal;
import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class StompChatController {

    private final ChatService chatService;
    private final UserService userService;

    @MessageMapping("/message")
    public void sendMessage(
            @Payload @Valid ChatMessageRequestDto messageDto,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        // 1. Principal 가져오기 시도
        Principal principal = headerAccessor.getUser();

        // 2. Principal이 없으면 Session Attributes에서 백업된 인증 객체 찾기 (이중 안전장치)
        if (principal == null) {
            Map<String, Object> sessionAttributes = headerAccessor.getSessionAttributes();
            if (sessionAttributes != null) {
                principal = (Principal) sessionAttributes.get("WS_AUTH_PRINCIPAL");
            }
        }

        // 3. 여전히 없으면 에러 처리
        if (principal == null) {
            log.warn("[STOMP] 인증 실패: Principal을 찾을 수 없습니다. Message: {}", messageDto);
            return;
        }

        String senderUid = principal.getName();
        log.info("[STOMP] 메시지 전송 요청 - User: {}, RoomId: {}", senderUid, messageDto.getRoomId());

        // 4. 로직 수행
        Long senderId = userService.findInternalIdByExternalId(senderUid);

        chatService.saveAndPublishMessage(
                senderId,
                messageDto.getRoomId(),
                messageDto.getContent(),
                messageDto.getType()
        );
    }
}