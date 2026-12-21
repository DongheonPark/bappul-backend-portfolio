package com.bappul.bappul.chat;

import com.bappul.bappul.user.User;
import com.bappul.bappul.user.UserRepository;
import com.bappul.bappul.user.UserResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.messaging.simp.SimpMessagingTemplate;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRoomRepository chatRoomRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /*
        두 사용자 간 채팅방 조회 또는 생성
        [FIX] 동시성 문제 해결:
        1. synchronized: 동시에 여러 스레드가 방을 만들지 못하도록 함
        2. ID 정렬: (UserA, UserB)와 (UserB, UserA)를 항상 같은 순서로 저장하여 중복 방지
    */
    @Transactional
    public ChatRoomResponseDto getOrCreateChatRoom(Long userAId, Long userBId) {
        // 1. ID 정렬 (작은 ID가 user1, 큰 ID가 user2가 되도록)
        Long u1Id = userAId < userBId ? userAId : userBId;
        Long u2Id = userAId < userBId ? userBId : userAId;

        User user1 = userRepository.findById(u1Id)
                .orElseThrow(() -> new RuntimeException("User 1을 찾을 수 없습니다."));
        User user2 = userRepository.findById(u2Id)
                .orElseThrow(() -> new RuntimeException("User 2를 찾을 수 없습니다."));

        // 2. 정렬된 ID 기준으로 방 조회
        Optional<ChatRoom> existingRoom = chatRoomRepository.findByUsers(user1, user2);

        ChatRoom chatRoom;
        if (existingRoom.isPresent()) {
            chatRoom = existingRoom.get();
        } else {
            try {
                // 3. 없으면 생성 (user1 < user2 순서 유지)
                ChatRoom newRoom = new ChatRoom();
                newRoom.setUser1(user1);
                newRoom.setUser2(user2);
                chatRoom = chatRoomRepository.saveAndFlush(newRoom);
            } catch (DataIntegrityViolationException e) {
                // 동시에 다른 요청이 먼저 생성한 경우 → 기존 방 조회
                chatRoom = chatRoomRepository.findByUsers(user1, user2)
                        .orElseThrow(() -> new RuntimeException("채팅방 조회에 실패했습니다."));
            }
        }

        // 4. 응답 생성
        UserResponseDto user1Dto = new UserResponseDto(user1);
        UserResponseDto user2Dto = new UserResponseDto(user2);

        return new ChatRoomResponseDto(chatRoom, user1Dto, user2Dto);
    }

    /*
        메시지 저장 (STOMP Controller에서 사용)
    */
    @Transactional
    public ChatMessage saveMessage(Long roomId, Long senderId, String content, ChatMessageType type) {
        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("발신자를 찾을 수 없습니다."));

        if (!room.getUser1().getId().equals(senderId) && !room.getUser2().getId().equals(senderId)) {
            throw new RuntimeException("해당 채팅방의 참여자가 아닙니다.");
        }

        ChatMessage message = new ChatMessage();
        message.setRoom(room);
        message.setSender(sender);
        message.setContent(content);
        message.setType(type);

        return chatMessageRepository.save(message);
    }

    @Transactional
    public ChatMessage saveAndPublishMessage(Long senderId,
                                             Long chatRoomId,
                                             String content,
                                             ChatMessageType type) {
        ChatMessage saved = saveMessage(chatRoomId, senderId, content, type);

        ChatMessageResponseDto responseDto = new ChatMessageResponseDto(saved);

        messagingTemplate.convertAndSend(
                "/sub/chat/room/" + chatRoomId,
                responseDto
        );

        return saved;
    }

    @Transactional
    public List<ChatMessage> getMessagesByRoom(Long roomId) {
        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));
        return chatMessageRepository.findByRoomOrderBySentAtAsc(room);
    }

    @Transactional
    public List<ChatRoom> getUserRooms(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("사용자를 찾을 수 없습니다."));
        return chatRoomRepository.findByUserOrderByLastMessageAtDesc(user);
    }

    @Transactional
    public List<ChatRoomResponseDto> getChatRoomsForUser(Long userId) {
        List<ChatRoom> rooms = getUserRooms(userId);

        return rooms.stream()
                .map(room -> {
                    UserResponseDto user1Dto = new UserResponseDto(room.getUser1());
                    UserResponseDto user2Dto = new UserResponseDto(room.getUser2());
                    return new ChatRoomResponseDto(room, user1Dto, user2Dto);
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public List<ChatMessageResponseDto> getMessagesByRoomId(Long roomId, Long requesterId, int limit) {
        ChatRoom room = chatRoomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (!room.getUser1().getId().equals(requesterId) && !room.getUser2().getId().equals(requesterId)) {
            throw new RuntimeException("해당 채팅방의 참여자가 아닙니다.");
        }

        List<ChatMessage> messages = chatMessageRepository.findByRoomOrderBySentAtAsc(room);

        return messages.stream()
                .limit(limit)
                .map(ChatMessageResponseDto::new)
                .collect(Collectors.toList());
    }
}