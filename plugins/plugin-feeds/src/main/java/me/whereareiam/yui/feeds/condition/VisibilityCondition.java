package me.whereareiam.yui.feeds.condition;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.Visibility;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code feeds:visibility: public}: the event's project is public, or {@code private}, at its service.
 */
@Component
public final class VisibilityCondition implements ConditionType.Single<FeedEvent, VisibilityCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		private final @NotNull Visibility visibility;

		@JsonCreator
		private Settings(@JsonProperty("visibility") @NotNull Visibility visibility) {
			this.visibility = visibility;
		}
	}

	@Override
	public @NotNull String name() {
		return "visibility";
	}

	@Override
	public @NotNull Class<FeedEvent> subject() {
		return FeedEvent.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull FeedEvent subject, @NotNull Settings settings) {
		return Outcome.when(subject.getProject().getVisibility() == settings.getVisibility());
	}
}
