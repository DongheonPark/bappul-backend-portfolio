package com.bappul.bappul.chat;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
public class ChatMessageResponseDto {
    private Long id;
    private Long roomId;
    private Long senderId;
    private String senderNickname; // User 엔티티의 닉네임을 가정
    private String content;
    private ChatMessageType type;
    private LocalDateTime sentAt;

    public ChatMessageResponseDto(ChatMessage message) {
        this.id = message.getId();
        this.roomId = message.getRoom().getId();
        this.senderId = message.getSender().getId();
        this.senderNickname = message.getSender().getUsername();
        this.content = message.getContent();
        this.type = message.getType();
        this.sentAt = message.getSentAt();
    }
}