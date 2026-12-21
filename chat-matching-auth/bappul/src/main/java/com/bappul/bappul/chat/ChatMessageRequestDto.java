package com.bappul.bappul.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChatMessageRequestDto {

    @NotNull(message = "채팅방 ID는 필수입니다.")
    private Long roomId;

    // senderId는 JWT에서 가져오므로 DTO에서는 생략

    @NotBlank(message = "메시지 내용은 필수입니다.")
    private String content;

    @NotNull(message = "메시지 타입은 필수입니다.")
    private ChatMessageType type;
}