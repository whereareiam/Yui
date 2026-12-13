package me.whereareiam.yui.rooms.departure;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.rooms.type.Departure;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Objects;

/**
 * What runs when an owner answers {@link LeavingPrompt}, or does not in time: each answer and the default are deadline
 * actions, found by their ids after a restart too.
 */
@Configuration
public class LeavingActions {
	@Bean
	public @NotNull DeadlineAction leavingKeep(@NotNull RoomDepartures departures) {
		return DeadlineAction.of(LeavingPrompt.KEEP, deadline -> departures.answered(room(deadline), Departure.KEEP));
	}

	@Bean
	public @NotNull DeadlineAction leavingPassOn(@NotNull RoomDepartures departures) {
		return DeadlineAction.of(LeavingPrompt.PASS_ON, deadline -> departures.answered(room(deadline), Departure.PASS_ON));
	}

	@Bean
	public @NotNull DeadlineAction leavingClose(@NotNull RoomDepartures departures) {
		return DeadlineAction.of(LeavingPrompt.CLOSE, deadline -> departures.answered(room(deadline), Departure.CLOSE));
	}

	@Bean
	public @NotNull DeadlineAction leavingPassTo(@NotNull RoomDepartures departures) {
		return DeadlineAction.of(LeavingPrompt.PASS_TO, deadline -> departures.passedTo(room(deadline), heir(deadline)));
	}

	@Bean
	public @NotNull DeadlineAction leavingUnanswered(@NotNull RoomDepartures departures) {
		return DeadlineAction.of(LeavingPrompt.UNANSWERED, deadline -> departures.unanswered(room(deadline)));
	}

	private static long room(Deadline deadline) {
		return Long.parseLong(deadline.getSubject());
	}

	private static long heir(Deadline deadline) {
		return Long.parseLong(Objects.requireNonNull(deadline.getAnswer(), "Passing a room on names whom to"));
	}
}
