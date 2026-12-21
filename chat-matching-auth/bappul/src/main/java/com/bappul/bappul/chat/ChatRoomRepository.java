package com.bappul.bappul.chat;

import com.bappul.bappul.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    // 특정 사용자가 참여하고 있는 모든 채팅방 조회 (최신 메시지 순)
    @Query("SELECT r FROM ChatRoom r WHERE r.user1 = :user OR r.user2 = :user ORDER BY r.lastMessageAt DESC")
    List<ChatRoom> findByUserOrderByLastMessageAtDesc(@Param("user") User user);

    // 두 사용자 간의 채팅방 조회
    @Query("SELECT r FROM ChatRoom r WHERE (r.user1 = :userA AND r.user2 = :userB) OR (r.user1 = :userB AND r.user2 = :userA)")
    Optional<ChatRoom> findByUsers(@Param("userA") User userA, @Param("userB") User userB);
}