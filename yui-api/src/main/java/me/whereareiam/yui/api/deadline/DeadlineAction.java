package me.whereareiam.yui.api.deadline;

import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * What runs when a {@link Deadline} passes, found by its id. Yui collects the beans of this type from its own context
 * and from each plugin's; a plugin's id is qualified with the plugin's ({@code expire} of {@code onboarding} is
 * {@code onboarding:expire}) and its deadlines wait while the plugin is stopped, to run once it is back.
 *
 * <pre>{@code
 * @Component
 * public class CloseIdleRoom implements DeadlineAction {
 *     public String getId() {
 *         return "close-idle";
 *     }
 *
 *     public void run(Deadline deadline) {
 *         rooms.close(Long.parseLong(deadline.getSubject()));
 *     }
 * }
 *
 * @Bean
 * public DeadlineAction remindHost(Rooms rooms) {
 *     return DeadlineAction.of("remind-host", deadline -> rooms.remindHost(deadline.getSubject()));
 * }
 * }</pre>
 */
public interface DeadlineAction {
	/**
	 * @return the action's id within its owner: lower-case letters, digits, {@code .} and {@code -}
	 */
	@NotNull String getId();

	/**
	 * Runs once the deadline passed; what it throws is logged. One set off by an answer to a prompt names who answered
	 * ({@link Deadline#getAnswerer()}).
	 *
	 * @param deadline the deadline, gone from the store already
	 */
	void run(@NotNull Deadline deadline);

	/**
	 * @param id  the action's id within its owner
	 * @param run what runs once a deadline of the action passed
	 * @return the action, to offer as a bean
	 */
	static @NotNull DeadlineAction of(@NotNull String id, @NotNull Consumer<Deadline> run) {
		return new DeadlineAction() {
			@Override
			public @NotNull String getId() {
				return id;
			}

			@Override
			public void run(@NotNull Deadline deadline) {
				run.accept(deadline);
			}
		};
	}
}
