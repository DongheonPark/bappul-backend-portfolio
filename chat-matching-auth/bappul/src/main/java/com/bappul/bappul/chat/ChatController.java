package com.bappul.bappul.chat;

import com.bappul.bappul.aimatch.MatchingService;
import com.bappul.bappul.aimatch.MatchingRequestDto;
import com.bappul.bappul.aimatch.dto.RecommendMatchDto;
import com.bappul.bappul.aimatch.dto.RecommendResponse;
import com.bappul.bappul.aimatch.dto.UserDto;
import com.bappul.bappul.user.*;

import com.bappul.bappul.aimatch.Attempt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final MatchingService matchingService;
    private final UserService userService;
    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;


    /*
        [AI Matching Step 1] 사용자 매칭 희망 정보를 대기열에 등록하고 추천을 받습니다.
    */
    @PostMapping("/api/chat/match/enqueue")
    public ResponseEntity<RecommendResponse> Matching(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody MatchingRequestDto requestDto) {

        String userIdStr = userDetails.getUsername();
        UserResponseDto userProfile = userService.getUserProfileByUid(userIdStr);

        UserDto aiUserDto = convertToAiUserDto(userIdStr, userProfile, requestDto);
        RecommendResponse response = matchingService.runAiRecommendation(aiUserDto, 5);

        return ResponseEntity.ok(response);
    }

    /*
        [AI Matching Step 2] 매칭 결과를 확인합니다.
    */
    @GetMapping("/api/chat/match/find")
    public ResponseEntity<List<UserResponseDto>> findMatch(@AuthenticationPrincipal UserDetails userDetails) {

        String userIdStr = userDetails.getUsername();

        // ★ [FIX 1] 외부 ID 문자열 → 내부 Long ID 조회
        Long currentUserId = userService.findInternalIdByExternalId(userIdStr);

        // ---------------------------------------------------------------------------
        // ★ [FIX 2] 이미 생성된 채팅방이 있는지 먼저 확인 (이미 매칭된 상태)
        // ---------------------------------------------------------------------------
        List<ChatRoomResponseDto> myRooms = chatService.getChatRoomsForUser(currentUserId);

        if (!myRooms.isEmpty()) {
            ChatRoomResponseDto latestRoom = myRooms.get(0);

            boolean iAmUser1 = latestRoom.getUser1().getId().equals(currentUserId);
            UserResponseDto partnerDto = iAmUser1 ? latestRoom.getUser2() : latestRoom.getUser1();

            log.info("[FIND MATCH] Found existing chat room. Returning partner: {}", partnerDto.getUsername());
            return ResponseEntity.ok(List.of(partnerDto));
        }

        // ---------------------------------------------------------------------------
        // 채팅방이 없다면, PENDING Attempt를 조회해서 AI 매칭 재시도
        // ---------------------------------------------------------------------------
        String aiUserId = "U" + userIdStr;
        Optional<Attempt> latestPendingAttempt = matchingService.findLatestPendingAttempt(aiUserId);

        if (latestPendingAttempt.isPresent()) {
            Attempt attempt = latestPendingAttempt.get();

            // 아직 만료 안 되었을 때만 재시도
            if (attempt.getExpiresAt().isAfter(LocalDateTime.now())) {
                try {
                    // --- AI 추천 재시도에 사용할 UserDto 구성 ---
                    User userEntity = userService.getUserEntityById(currentUserId);

                    String originalGender = Optional.ofNullable(userEntity.getGender())
                            .map(Enum::name)
                            .orElse("")
                            .toUpperCase();
                    String finalGender = switch (originalGender) {
                        case "MALE" -> "M";
                        case "FEMALE" -> "F";
                        default -> originalGender;
                    };

                    ObjectNode prefsNode = (ObjectNode) objectMapper.readTree(attempt.getPrefsJson());

                    List<String> menuPref = null;
                    if (prefsNode.has("menu_pref") && prefsNode.get("menu_pref").isArray()) {
                        menuPref = objectMapper.convertValue(
                                prefsNode.get("menu_pref"),
                                objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
                        );
                    }

                    UserDto aiReadyUser = new UserDto(
                            aiUserId,
                            attempt.getWindowStart().toString(),
                            attempt.getWindowEnd().toString(),
                            menuPref,
                            prefsNode.has("duration_min") ? prefsNode.get("duration_min").asInt() : 0,
                            String.valueOf(userEntity.getGrade()),
                            userEntity.getMajor().name(),
                            finalGender,
                            prefsNode.has("wait_min") ? prefsNode.get("wait_min").asDouble() : 0.0,
                            prefsNode.has("venue") ? prefsNode.get("venue").asText(null) : null
                    );

                    // --- AI 서버에 재추천 요청 ---
                    RecommendResponse res = matchingService.recommend(aiReadyUser, 1);

                    List<RecommendMatchDto> topKMatches = res.top_k();
                    if (topKMatches != null && !topKMatches.isEmpty()) {

                        // 이제는 RecommendMatchDto를 직접 사용
                        RecommendMatchDto bestMatch = topKMatches.get(0);
                        Long matchedUserId = null;

                        String matchedExternalIdWithUPrefix = bestMatch.user_id(); // 예: "U4528423042"
                        String matchedExternalIdString = null;

                        try {
                            if (matchedExternalIdWithUPrefix != null &&
                                    matchedExternalIdWithUPrefix.toUpperCase().startsWith("U")) {
                                matchedExternalIdString = matchedExternalIdWithUPrefix.substring(1);
                            } else {
                                matchedExternalIdString = matchedExternalIdWithUPrefix;
                            }

                            matchedUserId = userService.findInternalIdByExternalId(matchedExternalIdString);

                        } catch (Exception e) {
                            log.error("[CHAT RETRY FAILED] Failed to find internal user ID for external ID: {}", matchedExternalIdString);
                        }

                        if (matchedUserId != null && !currentUserId.equals(matchedUserId)) {

                            // 채팅방 생성 또는 조회
                            chatService.getOrCreateChatRoom(currentUserId, matchedUserId);

                            // Attempt 상태 MATCHED로 업데이트
                            matchingService.markUserAsMatched(aiUserId);                    // 나
                            matchingService.markUserAsMatched(matchedExternalIdWithUPrefix); // 상대

                            // 상대 유저 정보 반환
                            User matchedUser = userService.getUserEntityById(matchedUserId);
                            return ResponseEntity.ok(List.of(new UserResponseDto(matchedUser)));
                        }
                    }

                } catch (Exception e) {
                    log.error("AI Recommendation Retry failed: {}", e.getMessage());
                }
            } else {
                log.info("Latest attempt expired for user: {}", userIdStr);
            }
        }

        // 여기까지 왔다는 건 아직 매칭된 사람이 없다는 뜻
        return ResponseEntity.ok(Collections.emptyList());
    }


    private UserDto convertToAiUserDto(String userIdStr, UserResponseDto userProfile, MatchingRequestDto requestDto) {

        String originalGender = Optional.ofNullable(userProfile.getGender())
                .orElse("").toUpperCase();
        String aiGender = switch (originalGender) {
            case "MALE" -> "M";
            case "FEMALE" -> "F";
            default -> originalGender;
        };

        String department = Optional.ofNullable(userProfile.getMajor())
                .orElse("");

        String finalGrade = Optional.ofNullable(userProfile.getGrade())
                .map(Object::toString)
                .orElse("");

        return new UserDto(
                "U" + userIdStr,
                requestDto.getStartTime(),
                requestDto.getEndTime(),
                requestDto.getMenuPref(),
                requestDto.getDurationMin(),
                finalGrade,
                department,
                aiGender,
                (double) requestDto.getWaitMin(),
                requestDto.getVenue()
        );
    }

    @PostMapping("/api/chat/room")
    public ResponseEntity<ChatRoomResponseDto> createOrGetChatRoom(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody @Valid ChatRoomRequestDto requestDto) {

        Long user1Id = userDetails.getUser().getId();
        Long user2Id = requestDto.getOpponentUserId();

        ChatRoomResponseDto chatRoom = chatService.getOrCreateChatRoom(user1Id, user2Id);

        return ResponseEntity.ok(chatRoom);
    }

    @GetMapping("/api/chat/rooms")
    public ResponseEntity<List<ChatRoomResponseDto>> getChatRoomList(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        User user = userDetails.getUser();
        Long userId = user.getId();
        List<ChatRoomResponseDto> rooms = chatService.getChatRoomsForUser(userId);

        return ResponseEntity.ok(rooms);
    }

    @GetMapping("/api/chat/room/{roomId}/messages")
    public ResponseEntity<List<ChatMessageResponseDto>> getPreviousMessages(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long roomId) {

        Long userId = userDetails.getUser().getId();
        List<ChatMessageResponseDto> messages = chatService.getMessagesByRoomId(roomId, userId, 100);

        return ResponseEntity.ok(messages);
    }

    @PostMapping("/api/chat/test/message")
    public ResponseEntity<String> sendTestMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody @Valid ChatMessageRequestDto messageDto) {

        Long senderId = userDetails.getUser().getId();

        chatService.saveAndPublishMessage(
                senderId,
                messageDto.getRoomId(),
                messageDto.getContent(),
                messageDto.getType()
        );

        return ResponseEntity.ok("HTTP로 메시지 전송 및 발행 완료. WebSocket 수신 확인 필요.");
    }
}