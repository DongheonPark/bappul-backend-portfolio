package com.bappul.bappul.chat;

import com.bappul.bappul.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "chat_message")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private ChatRoom room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "sent_at", updatable = false, nullable = false)
    private LocalDateTime sentAt = LocalDateTime.now();

    // 메시지 상태 (예: 읽음이나 읽지않음 등, 여기서는 기본)
    @Enumerated(EnumType.STRING)
    private ChatMessageType type;

    @PrePersist
    protected void onCreate() {
        this.sentAt = LocalDateTime.now();
    }
}