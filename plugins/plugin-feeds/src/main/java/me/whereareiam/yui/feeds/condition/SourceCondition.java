package me.whereareiam.yui.feeds.condition;

import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code feeds:source}: the source that sent the event is one of the listed, such as {@code github} or {@code modrinth}.
 */
@Component
public final class SourceCondition implements ConditionType.Single<FeedEvent, NamePatterns> {
	@Override
	public @NotNull String name() {
		return "source";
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
		return Outcome.when(settings.match(subject.getSource().getKey()));
	}
}
