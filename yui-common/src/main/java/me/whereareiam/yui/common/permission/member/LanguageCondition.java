package me.whereareiam.yui.common.permission.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.AnyOfCondition;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * {@code language: de}: the actor speaks one of the listed languages, as their primary or an additional one.
 */
@Component
public final class LanguageCondition implements ConditionType.Single<Actor, LanguageCondition.Settings>,
		AnyOfCondition<LanguageCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The languages of which the actor speaks one.
		 */
		private final @NotNull List<DiscordLocale> languages;

		@JsonCreator
		private Settings(@JsonProperty("languages") @NotNull List<DiscordLocale> languages) {
			this.languages = languages;
		}
	}

	@Override
	public @NotNull String name() {
		return "language";
	}

	@Override
	public @NotNull Class<Actor> subject() {
		return Actor.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Actor subject, @NotNull Settings settings) {
		return Outcome.when(settings.getLanguages().stream().anyMatch(subject.getFluctlight()::speaks));
	}

	@Override
	public @NotNull Set<DiscordLocale> values(@NotNull Settings settings) {
		return Set.copyOf(settings.getLanguages());
	}
}
