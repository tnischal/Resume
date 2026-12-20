package dev.nischal.portfolio.project1.repo;

import dev.nischal.portfolio.project1.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Spring Data access to the ChatMessage table. Writes go through the matching DAO so they are tracked and audited. */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByConversationIdOrderByIdAsc(String conversationId);
}
