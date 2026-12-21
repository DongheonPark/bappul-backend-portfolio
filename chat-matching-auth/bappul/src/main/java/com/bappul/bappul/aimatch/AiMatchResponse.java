package com.bappul.bappul.aimatch;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AiMatchResponse {

    // 즉시 매칭 성공 여부
    private boolean matched;

    // 매칭 성공 시 채팅방 ID, 아니면 null
    private Long chatRoomId;
}
