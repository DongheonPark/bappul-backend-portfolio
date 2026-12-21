package com.bappul.bappul.aimatch;

import com.bappul.bappul.aimatch.client.AiClient;
import com.bappul.bappul.aimatch.dto.RecommendMatchDto;
import com.bappul.bappul.aimatch.dto.RecommendResponse;
import com.bappul.bappul.aimatch.dto.UserDto;
import com.bappul.bappul.chat.ChatService;
import com.bappul.bappul.chat.ChatRoomResponseDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import com.bappul.bappul.user.UserService;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.List;
import java.util.Collection;
import java.util.Collections;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.GrantedAuthority;


@Service
public class MatchingService {

    // SecurityContext용 내부 UserDetails
    private static class SystemUserDetails implements UserDetails {
        private final String username;
        public SystemUserDetails(String username) { this.username = username; }
        @Override public String getUsername() { return username; }
        @Override public String getPassword() { return null; }
        @Override public boolean isEnabled() { return true; }
        @Override public boolean isCredentialsNonExpired() { return true; }
        @Override public boolean isAccountNonLocked() { return true; }
        @Override public boolean isAccountNonExpired() { return true; }
        @Override public Collection<? extends GrantedAuthority> getAuthorities() { return Collections.emptyList(); }
    }

    private final AttemptRepository attempts;
    private final AiClient ai;
    private final ObjectMapper om;
    private final ChatService chatService;
    private final UserService userService;

    public MatchingService(
            AttemptRepository attempts,
            AiClient ai,
            ObjectMapper om,
            ChatService chatService,
            UserService userService
    ) {
        this.attempts = attempts;
        this.ai = ai;
        this.om = om;
        this.chatService = chatService;
        this.userService = userService;
    }


    // ⭐ AI 추천 + 즉시 매칭
    @Transactional
    public RecommendResponse runAiRecommendation(UserDto u, int topK) {

        try {
            // gender 변환
            String originalGender = Optional.ofNullable(u.gender()).orElse("").toUpperCase();
            String aiGender = switch (originalGender) {
                case "MALE" -> "M";
                case "FEMALE" -> "F";
                default -> originalGender;
            };

            UserDto dbReadyUser = new UserDto(
                    u.user_id(), u.start_time(), u.end_time(), u.menu_pref(),
                    u.duration_min(), u.grade(), u.department(), aiGender,
                    u.wait_min(), u.venue()
            );

            // prefs JSON 저장
            var prefs = om.createObjectNode();
            prefs.put("dept", dbReadyUser.department());
            prefs.put("grade", dbReadyUser.grade());
            prefs.put("gender", dbReadyUser.gender());
            prefs.put("wait_min", dbReadyUser.wait_min());
            prefs.put("duration_min", dbReadyUser.duration_min());
            if (dbReadyUser.venue() != null) prefs.put("venue", dbReadyUser.venue());
            if (dbReadyUser.menu_pref() != null) {
                var arr = om.createArrayNode();
                dbReadyUser.menu_pref().forEach(arr::add);
                prefs.set("menu_pref", arr);
            }

            enqueue(dbReadyUser, om.writeValueAsString(prefs), 5);

            // ⭐ AI 호출
            RecommendResponse res = recommend(dbReadyUser, topK);

            // ⭐ 즉시 매칭 처리
            List<RecommendMatchDto> topKMatches = res.top_k();

            if (topKMatches != null && !topKMatches.isEmpty()) {

                RecommendMatchDto bestMatch = topKMatches.get(0);

                if (bestMatch != null && bestMatch.user_id() != null) {

                    // AI 응답 user_id
                    String matchedExternalIdWithUPrefix = bestMatch.user_id();
                    String matchedExternalIdString =
                            matchedExternalIdWithUPrefix.startsWith("U")
                                    ? matchedExternalIdWithUPrefix.substring(1)
                                    : matchedExternalIdWithUPrefix;

                    // 요청자 외부 ID
                    String requesterExternalId = dbReadyUser.user_id();
                    String requesterIdWithoutU =
                            requesterExternalId.startsWith("U")
                                    ? requesterExternalId.substring(1)
                                    : requesterExternalId;

                    // 내부 ID 조회
                    Long requesterInternalId = userService.findInternalIdByExternalId(requesterIdWithoutU);
                    Long matchedInternalId = userService.findInternalIdByExternalId(matchedExternalIdString);

                    if (matchedInternalId != null && requesterInternalId != null
                            && !requesterInternalId.equals(matchedInternalId)) {

                        processSuccessfulMatch(
                                requesterInternalId,
                                matchedInternalId,
                                requesterExternalId,
                                matchedExternalIdWithUPrefix
                        );

                        System.out.println("[IMMEDIATE MATCH SUCCESS] " + requesterExternalId
                                + " matched with " + matchedExternalIdWithUPrefix);

                    } else {
                        System.out.println("[IMMEDIATE MATCH] invalid or self → pending");
                    }

                } else {
                    System.out.println("[IMMEDIATE MATCH] missing user_id → pending");
                }

            } else {
                System.out.println("[IMMEDIATE MATCH] no result → pending");
            }

            return res;

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("AI 추천 과정에서 오류가 발생했습니다.");
        }
    }



    // ⭐ 대기열 저장
    @Transactional(transactionManager = "aiMatchTransactionManager", propagation = Propagation.REQUIRES_NEW)
    public Attempt enqueue(UserDto u, String prefsJson, int ttlMinutes) {

        Attempt a = new Attempt();
        a.setUserId(u.user_id());
        a.setPrefsJson(prefsJson);

        try {
            if (u.start_time() == null || u.end_time() == null)
                throw new IllegalArgumentException("start_time / end_time 누락");

            a.setWindowStart(LocalTime.parse(u.start_time()));
            a.setWindowEnd(LocalTime.parse(u.end_time()));

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("시간 파싱 오류: " + e.getMessage());
        }

        a.setStatus(Attempt.Status.PENDING);
        a.setExpiresAt(LocalDateTime.now().plusMinutes(5));

        return attempts.save(a);
    }


    // ⭐ AI 서버 호출
    public RecommendResponse recommend(UserDto u, int topK) {

        Authentication original = SecurityContextHolder.getContext().getAuthentication();

        Authentication tempAuth =
                new UsernamePasswordAuthenticationToken(
                        new SystemUserDetails("SYSTEM_AI_CALL"),
                        null,
                        Collections.emptyList()
                );

        SecurityContextHolder.getContext().setAuthentication(tempAuth);

        try {
            ObjectNode userNode = om.valueToTree(u);

            var req = om.createObjectNode();
            req.set("new_user", userNode);
            req.put("top_k", topK);

            return ai.recommendJsonNode(req);

        } finally {
            SecurityContextHolder.getContext().setAuthentication(original);
        }
    }



    // ⭐ Attempt → UserDto 변환
    private UserDto reconstructUserDto(Attempt attempt) throws Exception {

        ObjectNode prefsNode = (ObjectNode) om.readTree(attempt.getPrefsJson());

        List<String> menuPrefList = null;
        if (prefsNode.has("menu_pref") && prefsNode.get("menu_pref").isArray()) {
            menuPrefList = om.convertValue(
                    prefsNode.get("menu_pref"),
                    om.getTypeFactory().constructCollectionType(List.class, String.class)
            );
        }

        return new UserDto(
                attempt.getUserId(),
                attempt.getWindowStart().toString(),
                attempt.getWindowEnd().toString(),
                menuPrefList,
                prefsNode.has("duration_min") ? prefsNode.get("duration_min").asInt() : 30,
                prefsNode.get("grade").asText(),
                prefsNode.get("dept").asText(),
                prefsNode.get("gender").asText(),
                prefsNode.has("wait_min") ? prefsNode.get("wait_min").asDouble() : 5.0,
                prefsNode.has("venue") ? prefsNode.get("venue").asText() : null
        );
    }



    // ⭐ 스케줄러 매칭
    public void findAndMatchPendingUsers() {

        LocalDateTime now = LocalDateTime.now();
        List<Attempt> active = attempts.findByStatusAndExpiresAtAfter(Attempt.Status.PENDING, now);

        if (active.isEmpty()) return;

        for (Attempt attempt : active) {

            try {
                if (attempt.getStatus() != Attempt.Status.PENDING) continue;

                UserDto requesterDto = reconstructUserDto(attempt);

                RecommendResponse res = recommend(requesterDto, 1);

                List<RecommendMatchDto> topK = res.top_k();

                if (topK == null || topK.isEmpty()) continue;

                RecommendMatchDto bestMatch = topK.get(0);

                if (bestMatch == null || bestMatch.user_id() == null) continue;

                String matchedExternal = bestMatch.user_id();
                String matchedExternalTrimmed =
                        matchedExternal.startsWith("U")
                                ? matchedExternal.substring(1)
                                : matchedExternal;

                String requesterExternal = requesterDto.user_id();
                String requesterTrimmed =
                        requesterExternal.startsWith("U")
                                ? requesterExternal.substring(1)
                                : requesterExternal;

                Long requesterId = userService.findInternalIdByExternalId(requesterTrimmed);
                Long matchedId = userService.findInternalIdByExternalId(matchedExternalTrimmed);

                if (matchedId != null && requesterId != null
                        && !requesterId.equals(matchedId)) {

                    processSuccessfulMatch(
                            requesterId,
                            matchedId,
                            requesterExternal,
                            matchedExternal
                    );
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // ⭐ 가장 최근 PENDING 상태의 Attempt 조회
    @Transactional(transactionManager = "aiMatchTransactionManager", readOnly = true)
    public Optional<Attempt> findLatestPendingAttempt(String userId) {
        return attempts.findTop1ByUserIdAndStatusOrderByCreatedAtDesc(
                userId,
                Attempt.Status.PENDING
        );
    }


    // ⭐ 매칭 완료 처리
    public ChatRoomResponseDto processSuccessfulMatch(
            Long userAId,
            Long userBId,
            String aiIdA,
            String aiIdB
    ) {
        ChatRoomResponseDto chatRoom =
                chatService.getOrCreateChatRoom(userAId, userBId);

        markUserAsMatched(aiIdA);
        markUserAsMatched(aiIdB);

        System.out.println("[MATCHING SUCCESS] ChatRoom="
                + chatRoom.getId()
                + ", Users=" + userAId + ", " + userBId);

        return chatRoom;
    }



    // ⭐ Attempt 상태 MATCHED로 변경
    @Transactional(transactionManager = "aiMatchTransactionManager")
    public void markUserAsMatched(String userId) {

        Optional<Attempt> latest =
                attempts.findTop1ByUserIdAndStatusOrderByCreatedAtDesc(
                        userId,
                        Attempt.Status.PENDING
                );

        if (latest.isPresent()) {
            Attempt attempt = latest.get();
            attempt.setStatus(Attempt.Status.MATCHED);
            attempts.save(attempt);

            System.out.println("[MATCHING] marked attempt "
                    + attempt.getId() + " (user=" + userId + ") MATCHED");

        } else {
            System.err.println("[MATCHING ERROR] No PENDING attempt for " + userId);
        }
    }



    // ⭐ 만료 시도 정리
    @Transactional(transactionManager = "aiMatchTransactionManager")
    public void cleanupExpiredAttempts() {

        LocalDateTime now = LocalDateTime.now();

        List<Attempt> expired =
                attempts.findByStatusAndExpiresAtBefore(
                        Attempt.Status.PENDING, now
                );

        if (!expired.isEmpty()) {
            expired.forEach(a -> a.setStatus(Attempt.Status.EXPIRED));
            attempts.saveAll(expired);
            attempts.flush();

            System.out.println("[CLEANUP] expired " + expired.size() + " attempts.");
        }
    }
}
