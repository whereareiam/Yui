package me.whereareiam.yui.common.permission.type.member;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.permission.Actor;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code permission: MODERATE_MEMBERS}: the actor has every listed Discord permission in Yui's guild.
 */
@Component
public final class PermissionCondition implements ConditionType.Single<Actor, PermissionCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The permissions the actor holds.
		 */
		private final @NotNull List<Permission> permissions;

		@JsonCreator
		private Settings(@JsonProperty("permissions") @NotNull List<Permission> permissions) {
			this.permissions = permissions;
		}
	}

	@Override
	public @NotNull String name() {
		return "permission";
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
		return Outcome.when(subject.member().map(member -> member.hasPermission(settings.getPermissions())).orElse(false));
	}
}
