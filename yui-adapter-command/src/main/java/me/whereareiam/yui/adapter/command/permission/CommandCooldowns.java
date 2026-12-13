package me.whereareiam.yui.adapter.command.permission;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.exception.command.CooldownActiveException;
import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.limit.Limits;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.model.command.CommandCooldown;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/**
 * A command's {@code cooldown}, a cooldown of {@link Limits} kept in memory, bucket {@code command:<group>}: a command
 * without a group is a group of its own.
 */
@Component
@RequiredArgsConstructor
public class CommandCooldowns {
	private final @NotNull Limits limits;
	private final @NotNull Clock clock;

	/**
	 * Starts the command's cooldown for the member, when it has one.
	 *
	 * @param member   the member's user id
	 * @param command  the command's id
	 * @param cooldown its cooldown, if any
	 * @throws CooldownActiveException when the member waits still
	 */
	public void start(long member, @NotNull String command, @Nullable CommandCooldown cooldown) {
		if (cooldown == null || !cooldown.isEnabled() || cooldown.getDuration() == null) return;
		if (cooldown.getDuration().getSeconds() <= 0) return;

		String group = cooldown.getGroup() == null || cooldown.getGroup().isBlank() ? command : cooldown.getGroup();
		Limit limit = Limit.cooldown("command:" + group, Duration.ofSeconds(cooldown.getDuration().getSeconds()));
		if (limits.take(limit, Subject.member(member)) instanceof Allowance.Waiting waiting)
			throw new CooldownActiveException(waiting.secondsLeft(clock.instant()));
	}
}
