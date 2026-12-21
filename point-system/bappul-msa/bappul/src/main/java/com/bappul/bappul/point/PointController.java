package com.bappul.bappul.point;

import com.bappul.bappul.user.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/points")
public class PointController {

    private final PointService pointService;

    /**
     * 포인트 내역 조회
     * GET /points/history
     */
    @GetMapping("/history")
    public ResponseEntity<List<PointHistoryResponseDto>> getPointHistory(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(pointService.getHistory(userDetails.getUser()));
    }
}
