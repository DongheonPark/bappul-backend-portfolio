package com.bappul.bappul.aimatch;

import com.bappul.bappul.aimatch.dto.RecommendMatchDto;
import com.bappul.bappul.aimatch.dto.RecommendResponse;
import com.bappul.bappul.aimatch.dto.UserDto;
import com.bappul.bappul.chat.ChatService;
import com.bappul.bappul.chat.ChatRoomResponseDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.bappul.bappul.user.UserService;
import com.bappul.bappul.user.User;

import java.security.Principal;
import java.util.Optional;
import java.util.List;

@RestController
@RequestMapping("/api/match")
public class MatchingController {

    private final MatchingService matchService;
    private final ChatService chatService;
    private final ObjectMapper om;
    private final UserService userService;

    public MatchingController(
            MatchingService matchService,
            ChatService chatService,
            ObjectMapper om,
            UserService userService
    ) {
        this.matchService = matchService;
        this.chatService = chatService;
        this.om = om;
        this.userService = userService;
    }

    @PostMapping("/recommend")
    public ResponseEntity<AiMatchResponse> recommend(
            @RequestBody UserDto user,
            @RequestParam(defaultValue = "1") int topK,
            Principal principal
    ) throws Exception {

        // 1. 현재 사용자 내부 ID
        String currentUserIdString = principal.getName();
        Long currentUserId = userService.findInternalIdByExternalId(currentUserIdString);
        User userEntity = userService.getUserEntityById(currentUserId);

        // 2. 성별 변환
        String originalGender = Optional.ofNullable(userEntity.getGender())
                .map(Enum::name)
                .orElse("")
                .toUpperCase();

        String finalGender = switch (originalGender) {
            case "MALE" -> "M";
            case "FEMALE" -> "F";
            default -> originalGender;
        };

        // 3. 외부 AI ID = "U" + 내부 ID
        String requesterAiId = "U" + currentUserIdString;

        // 4. AI 서버에 보낼 UserDto 구성
        UserDto aiReadyUser = new UserDto(
                requesterAiId,
                user.start_time(),
                user.end_time(),
                user.menu_pref(),
                user.duration_min(),
                String.valueOf(userEntity.getGrade()),
                userEntity.getMajor().name(),
                finalGender,
                user.wait_min(),
                user.venue()
        );

        // 5. 즉시 실행 + 대기열 등록 + Attempt 입력 + 추천 호출까지 MatchingService가 수행
        RecommendResponse res = matchService.runAiRecommendation(aiReadyUser, topK);

        // 6. 추천 결과 읽기
        List<RecommendMatchDto> matches = res.top_k();

        if (matches != null && !matches.isEmpty()) {

            RecommendMatchDto bestMatch = matches.get(0);

            if (bestMatch != null && bestMatch.user_id() != null) {

                String matchedExternal = bestMatch.user_id();            // ex: "U4528423042"
                String matchedTrimmed = matchedExternal.startsWith("U")
                        ? matchedExternal.substring(1)
                        : matchedExternal;

                Long matchedInternalId =
                        userService.findInternalIdByExternalId(matchedTrimmed);

                // ★ 바로 매칭 성공 가능하다면
                if (matchedInternalId != null && !matchedInternalId.equals(currentUserId)) {

                    ChatRoomResponseDto chatRoom =
                            matchService.processSuccessfulMatch(
                                    currentUserId,
                                    matchedInternalId,
                                    requesterAiId,
                                    matchedExternal
                            );

                    // 성공 응답
                    return ResponseEntity.ok(
                            new AiMatchResponse(true, chatRoom.getId())
                    );
                }
            }
        }

        // 즉시 매칭 X → pending 응답 반환
        return ResponseEntity.ok(new AiMatchResponse(false, null));
    }
}
