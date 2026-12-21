package com.bappul.bappul.aimatch;

import com.bappul.bappul.aimatch.Attempt.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    // AI가 조회하는 쿼리에 맞춰 메소드 정의 (기존)
    List<Attempt> findTop200ByStatusAndExpiresAtAfterOrderByCreatedAtAsc(Status status, LocalDateTime now);

    // 상태가 PENDING이면서 만료 시간(expiresAt)이 현재 시간보다 빠른 시도들을 조회 (기존: 만료 정리용)
    List<Attempt> findByStatusAndExpiresAtBefore(Attempt.Status status, LocalDateTime expiresAt);
    
    // ★★★ FIX: 매칭 재시도 로직에서 사용할 메서드 추가 (만료되지 않은 PENDING 시도 조회) ★★★
    List<Attempt> findByStatusAndExpiresAtAfter(Attempt.Status status, LocalDateTime expiresAt);
    
    // userId와 PENDING 상태인 가장 최근 시도를 찾는 메서드 (기존)
    Optional<Attempt> findTop1ByUserIdAndStatusOrderByCreatedAtDesc(String userId, Attempt.Status status);
}