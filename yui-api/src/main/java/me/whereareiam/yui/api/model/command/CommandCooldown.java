package me.whereareiam.yui.api.model.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.Nullable;

/**
 * How long a member waits before using a command again. Commands of one {@code group} share their wait; without a
 * group, each command waits on its own.
 */
@Getter
@Builder
@Jacksonized
@AllArgsConstructor
public class CommandCooldown {
	private final boolean enabled;
	private final @Nullable Duration duration;
	private final @Nullable String group;
}
