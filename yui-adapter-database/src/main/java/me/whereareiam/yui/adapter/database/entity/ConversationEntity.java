package me.whereareiam.yui.adapter.database.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A row of {@code yui_conversations}, with its members in {@code yui_conversation_members}: one conversation Yui has
 * open.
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
	@CollectionTable(name = "yui_conversation_members", joinColumns = @JoinColumn(name = "channel_id"))
	@Column(name = "member_id", nullable = false)
	private @NotNull Set<Long> members = new LinkedHashSet<>();

	@Column(name = "opened_at", nullable = false)
	private @NotNull Instant openedAt;

	/**
	 * @param conversation the conversation the row keeps
	 */
	public ConversationEntity(@NotNull ConversationPersistence.Stored conversation) {
		this.channelId = conversation.getChannel();
		this.purpose = conversation.getPurpose();
		this.type = conversation.getType();
		this.members = new LinkedHashSet<>(conversation.getMembers());
		this.openedAt = conversation.getOpenedAt();
	}

	/**
	 * @return the conversation the row keeps
	 */
	public @NotNull ConversationPersistence.Stored toStored() {
		return new ConversationPersistence.Stored(channelId, purpose, type, Set.copyOf(members), openedAt);
	}
}
