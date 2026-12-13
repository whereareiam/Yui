package me.whereareiam.yui.common.permission.type.location;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.permission.Location;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code scope: guild}: the member acts in a server, or in a direct message ({@code direct}).
 */
@Component
public final class ScopeCondition implements ConditionType.Single<Location, ScopeCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * Where the member has to act.
		 */
		private final @NotNull Scope scope;

		@JsonCreator
		private Settings(@JsonProperty("scope") @NotNull Scope scope) {
			this.scope = scope;
		}
	}

	/**
	 * Where a member acts.
	 */
	public enum Scope {
		GUILD,
		DIRECT
	}

	@Override
	public @NotNull String name() {
		return "scope";
	}

	@Override
	public @NotNull Class<Location> subject() {
		return Location.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Location subject, @NotNull Settings settings) {
		return Outcome.when(settings.getScope() == (subject.inServer() ? Scope.GUILD : Scope.DIRECT));
	}
}
