package me.whereareiam.yui.tickets.open;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What opening a ticket asks, page by page: the topic, whether others share the problem and who, and the description;
 * with where it was asked for, which decides where the thread opens.
 */
@Getter
@Setter
@RequiredArgsConstructor
public class TicketDraft {
	/**
	 * The channel the ticket was asked for in, by id; {@code null} in a direct message.
	 */
	private final @Nullable Long askedIn;

	private @Nullable String topic;

	/**
	 * Whether someone else has the problem; {@code null} until answered.
	 */
	private @Nullable Boolean others;

	private @NotNull List<Long> people = new ArrayList<>();

	private @Nullable String description;
}
