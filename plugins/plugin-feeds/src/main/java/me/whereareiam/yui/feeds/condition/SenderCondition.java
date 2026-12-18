package me.whereareiam.yui.feeds.condition;

import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code feeds:sender}: one of the listed senders did it, by their name at its service. A star stands for any
 * characters.
 */
@Component
public final class SenderCondition implements ConditionType.Single<FeedEvent, NamePatterns> {
	@Override
	public @NotNull String name() {
		return "sender";
	}

	@Override
	public @NotNull Class<FeedEvent> subject() {
		return FeedEvent.class;
	}

	@Override
	public @NotNull Class<NamePatterns> settings() {
		return NamePatterns.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull FeedEvent subject, @NotNull NamePatterns settings) {
		return Outcome.when(settings.match(subject.senderName()));
	}
}
