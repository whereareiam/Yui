package me.whereareiam.yui.adapter.database.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.entity.conversation.ConversationEntity;
import me.whereareiam.yui.adapter.database.repository.ConversationRepository;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Keeps the conversations Yui has open in {@code yui_conversations} and everyone in them, with their part, in
 * {@code yui_conversation_people}.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ConversationPersistenceAdapter implements ConversationPersistence {
	private final @NotNull ConversationRepository conversations;

	@Override
	public void save(@NotNull Stored conversation) {
		conversations.save(new ConversationEntity(conversation));
	}

	@Override
	public void remove(long channel) {
		conversations.deleteById(channel);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull List<Stored> all() {
		return conversations.findAll().stream().map(ConversationEntity::toStored).toList();
	}
}
