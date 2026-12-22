package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of a route's {@code events}: a kind, {@code pull_request}, which takes its every action, or a kind and one
 * action, {@code pull_request.merged}.
 */
@Getter
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class EventFilter {
	private final @NotNull EventKind kind;
	private final @Nullable EventAction action;

	/**
	 * @param text the entry as the file writes it
	 * @return the filter
	 * @throws IllegalArgumentException when it names no kind, or an action its kind does not have
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull EventFilter of(@NotNull String text) {
		int dot = text.indexOf('.');
		String kindKey = dot < 0 ? text : text.substring(0, dot);
		EventKind kind = EventKind.of(kindKey)
				.orElseThrow(() -> new IllegalArgumentException("Feeds knows no events of the kind " + kindKey));
		if (dot < 0) return new EventFilter(kind, null);

		String actionKey = text.substring(dot + 1);
		EventAction action = EventAction.of(actionKey)
				.filter(kind.getActions()::contains)
				.orElseThrow(() -> new IllegalArgumentException("A " + kindKey + " event is never " + actionKey));

		return new EventFilter(kind, action);
	}

	/**
	 * @param event an event
	 * @return whether the filter takes it
	 */
	public boolean takes(@NotNull FeedEvent event) {
		return event.getKind() == kind && (action == null || event.getAction() == action);
	}

	@Override
	public String toString() {
		return action == null ? kind.getKey() : kind.getKey() + "." + action.getKey();
	}
}
