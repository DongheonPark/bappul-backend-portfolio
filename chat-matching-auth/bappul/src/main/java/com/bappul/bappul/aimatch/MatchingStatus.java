package com.bappul.bappul.aimatch;
public enum MatchingStatus {
    PENDING,    // 매칭 대기 중
    MATCHED,    // 매칭 성공
    EXPIRED,    // 5분 초과로 만료
    CANCELLED   // 사용자가 취소
}