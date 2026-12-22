package me.whereareiam.yui.adapter.database.server.entity.conversation;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A row of {@code yui_conversations}, with everyone in it and their part in {@code yui_conversation_people}: one
 * conversation Yui has open.
 */
@Getter
@Entity
@Table(name = "yui_conversations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConversationEntity {
	@Id
	@Column(name = "channel_id", nullable = false)
	private long channelId;

	@Column(nullable = false, length = 64)
	private @NotNull String purpose;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private @NotNull ConversationType type;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "yui_conversation_people", joinColumns = @JoinColumn(name = "channel_id"))
	@MapKeyColumn(name = "user_id")
	private @NotNull Map<Long, ConversationPartEmbeddable> people = new LinkedHashMap<>();

	@Column(name = "closing_paused", nullable = false)
	private boolean closingPaused;

	@Column(name = "opened_at", nullable = false)
	private @NotNull Instant openedAt;

	/**
	 * @param conversation the conversation the row keeps
	 */
	public ConversationEntity(@NotNull ConversationPersistence.Stored conversation) {
		this.channelId = conversation.getChannel();
		this.purpose = conversation.getPurpose();
		this.type = conversation.getType();
		conversation.getPeople().forEach((user, part) -> this.people.put(user, new ConversationPartEmbeddable(part)));
		this.closingPaused = conversation.isClosingPaused();
		this.openedAt = conversation.getOpenedAt();
	}

	/**
	 * @return the conversation the row keeps
	 */
	public @NotNull ConversationPersistence.Stored toStored() {
		Map<Long, ConversationPart> parts = new LinkedHashMap<>();
		people.forEach((user, part) -> parts.put(user, part.toPart()));

		return new ConversationPersistence.Stored(channelId, purpose, type, parts, closingPaused, openedAt);
	}
}
