package me.whereareiam.yui.tickets.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A ticket: its thread, topic, description and openers, who claimed it, and when and why it closed. Its number is its
 * id.
 */
@Getter
@Setter
@Entity
@Table(name = "tickets_tickets")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TicketEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private @Nullable Long id;

	@Column(name = "channel_id", nullable = false)
	private long channelId;

	@Column(nullable = false, length = 64)
	private @NotNull String topic;

	@Column(nullable = false, length = 4000)
	private @NotNull String description;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "tickets_openers", joinColumns = @JoinColumn(name = "ticket_id"))
	@Column(name = "user_id", nullable = false)
	private @NotNull Set<Long> openers = new LinkedHashSet<>();

	@Column(name = "claimer_id")
	private @Nullable Long claimerId;

	@Column(name = "opened_at", nullable = false)
	private @NotNull Instant openedAt;

	@Embedded
	private @NotNull TicketClosure closure = TicketClosure.open();

	/**
	 * @param thread      its thread, by id
	 * @param topic       the topic's id
	 * @param description what the openers need
	 * @param openers     the openers, by user id
	 * @param openedAt    when it opened
	 */
	public TicketEntity(long thread, @NotNull String topic, @NotNull String description, @NotNull Set<Long> openers,
						@NotNull Instant openedAt) {
		this.channelId = thread;
		this.topic = topic;
		this.description = description;
		this.openers = new LinkedHashSet<>(openers);
		this.openedAt = openedAt;
	}

	/**
	 * @return its number, 0 before it is stored
	 */
	public long getNumber() {
		return id == null ? 0 : id;
	}

	/**
	 * @return whether it is open
	 */
	public boolean isOpen() {
		return closure.getClosedAt() == null;
	}
}
