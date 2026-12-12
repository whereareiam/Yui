package me.whereareiam.yui.tickets.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * When and why a ticket closed; empty while it is open.
 */
@Getter
@Embeddable
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TicketClosure {
	@Column(name = "closed_at")
	private @Nullable Instant closedAt;

	@Column(name = "close_reason", length = 1024)
	private @Nullable String reason;

	/**
	 * @return the closure of an open ticket
	 */
	public static TicketClosure open() {
		return new TicketClosure(null, null);
	}
}
