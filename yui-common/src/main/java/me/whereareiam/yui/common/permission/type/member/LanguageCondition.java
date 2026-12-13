package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.RoleBackedCondition;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * {@code language: de}: the actor speaks one of the listed languages, as their primary or an additional one. The roles
 * of the languages stand for it when every listed language has one.
 */
@Component
@RequiredArgsConstructor
public final class LanguageCondition implements ConditionType.Single<Actor, LanguageCondition.Settings>,
		RoleBackedCondition<LanguageCondition.Settings> {
	private final @NotNull LanguagesProvider languages;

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
	public @NotNull Optional<List<RoleRef>> roles(@NotNull Settings settings) {
		return RoleBackedCondition.all(settings.getLanguages(), languages.get()::role);
	}
}
