package com.bappul.bappul.point;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class PointHistoryResponseDto {

    private Long id;
    private PointType type;
    private int amount;
    private String reason;
    private LocalDateTime createdAt;

    public PointHistoryResponseDto(PointHistory history) {
        this.id = history.getId();
        this.type = history.getType();
        this.amount = history.getAmount();
        this.reason = history.getReason();
        this.createdAt = history.getCreatedAt();
    }
}
