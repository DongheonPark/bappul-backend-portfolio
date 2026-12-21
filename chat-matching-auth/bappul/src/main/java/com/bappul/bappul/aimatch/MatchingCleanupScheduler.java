package com.bappul.bappul.aimatch;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MatchingCleanupScheduler {

    private final MatchingService matchingService;

    // 1. 매칭 만료 정리 (5분 주기)
    @Scheduled(fixedRate = 300000) // 5분 = 300,000ms
    public void runCleanupJob() {
        System.out.println("[CLEANUP] Checking for expired matching attempts...");
        matchingService.cleanupExpiredAttempts();
    }
    
    // 2. 매칭 재시도 작업 추가 (1분 주기)
    // AI 팀원의 요구사항: 5분 만료 시간 내에서 1분마다 매칭을 재시도합니다.
    @Scheduled(fixedRate = 60000) // 1분 = 60,000ms
    public void runScheduledMatchJob() {
        // ★ 수정: 매칭 시도 유무에 관계없이 출력되던 로그를 제거했습니다.
        matchingService.findAndMatchPendingUsers();
    }

}