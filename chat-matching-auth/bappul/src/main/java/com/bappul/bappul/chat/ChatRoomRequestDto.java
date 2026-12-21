package com.bappul.bappul.chat;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChatRoomRequestDto {
    @NotNull(message = "상대방 ID는 필수입니다.")
    private Long opponentUserId; 
}