package com.bappul.bappul.chat;

import com.bappul.bappul.user.UserResponseDto;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ChatRoomResponseDto {
    private Long id;
    private UserResponseDto user1;
    private UserResponseDto user2;
    private LocalDateTime lastMessageAt;

    public ChatRoomResponseDto(ChatRoom room, UserResponseDto user1, UserResponseDto user2) {
        this.id = room.getId();
        this.user1 = user1;
        this.user2 = user2;
        this.lastMessageAt = room.getLastMessageAt();
    }
}