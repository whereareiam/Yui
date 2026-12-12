package me.whereareiam.yui.tickets.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * One topic of {@code topics.yml}: where it is suggested, where its tickets open, and who helps with it. Its name and
 * description are texts of {@code messages/<locale>/topics.yml}.
 *
 * <pre>{@code
 * socialismus:
 *   suggest:
 *     - categories: [socialismus]
 *   access:
 *     - level: moderate
 *       requires: [ { role: socialismus-team } ]
 * }</pre>
 */
@Getter
public class Topic {
	/**
	 * Where the topic is suggested, the conditions of {@code commands.yml} checked for the member and where they ask;
	 * never when it has none.
	 */
	private final @NotNull Requirements suggest;

	/**
	 * The channel its tickets' threads open under, an Atlas name or an id; without it, the channel the ticket was opened
	 * in.
	 */
	private final @Nullable ChannelRef thread;

	/**
	 * Who helps with its tickets, as Authority's access entries: {@code write} answers, {@code moderate} also claims,
	 * moves and closes any ticket, {@code read} is not added and may join.
	 */
	private final @NotNull List<AccessEntry> access;

	@JsonCreator
	public Topic(
			@JsonProperty("suggest") @Nullable Requirements suggest,
			@JsonProperty("thread") @Nullable ChannelRef thread,
			@JsonProperty("access") @Nullable List<AccessEntry> access
	) {
		this.suggest = Objects.requireNonNullElseGet(suggest, Requirements::none);
		this.thread = thread;
		this.access = List.copyOf(Objects.requireNonNullElse(access, List.of()));
	}

	/**
	 * @return whether it is suggested anywhere: it has conditions to suggest it by
	 */
	public boolean isSuggested() {
		return !suggest.getConditions().items().isEmpty();
	}
}
