package dev.nischal.portfolio.project1.entity;

import dev.nischal.portfolio.project1.entity.enums.ChatRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "chat_messages")
@Getter @Setter @NoArgsConstructor
public class ChatMessage extends TimestampedEntity {
    private String conversationId;
    private Long customerId;
    @Enumerated(EnumType.STRING)
    private ChatRole role;
    @Column(length = 4000)
    private String text;

    public static ChatMessage of(String conversationId, Long customerId, ChatRole role, String text) {
        ChatMessage m = new ChatMessage();
        m.setConversationId(conversationId);
        m.setCustomerId(customerId);
        m.setRole(role);
        m.setText(text);
        return m;
    }
}
