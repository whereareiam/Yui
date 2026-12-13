package me.whereareiam.yui.feeds.condition;

import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code feeds:project}: the event happened in one of the listed projects, such as {@code whereareiam/Yui}. A star stands
 * for any characters, so {@code arcadeya/} with a star is every repository of {@code arcadeya}.
 */
@Component
public final class ProjectCondition implements ConditionType.Single<FeedEvent, NamePatterns> {
	@Override
	public @NotNull String name() {
		return "project";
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
		return Outcome.when(settings.match(subject.getProject().getName()));
	}
}
