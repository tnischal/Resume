package dev.nischal.portfolio.project1.dao;

import dev.nischal.portfolio.project1.entity.ChatMessage;
import dev.nischal.portfolio.project1.entity.enums.ChatRole;
import dev.nischal.portfolio.project1.repo.ChatMessageRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Chat transcript per conversation (customer, AI bot and Help Desk messages). */
@Repository
public class ChatDao extends TrackedDao<ChatMessage, ChatMessageRepository> {

    public ChatDao(ChatMessageRepository repository, ChangeTracker tracker) {
        super(repository, tracker, "chat_messages", "chat message");
    }

    public ChatMessage append(String conversationId, Long customerId, ChatRole role, String text) {
        return insert(ChatMessage.of(conversationId, customerId, role, text));
    }

    public List<ChatMessage> conversation(String conversationId) {
        return repository.findByConversationIdOrderByIdAsc(conversationId);
    }
}
