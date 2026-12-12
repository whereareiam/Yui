package me.whereareiam.yui.api.deadline.prompt;

import org.jetbrains.annotations.NotNull;

import java.util.function.BiPredicate;

/**
 * Who may answer the prompts whose {@link Answerers} name this check, found by its id. Yui asks it each time someone
 * presses an answer, so it reads how things are then, such as who is in a room now, also after a restart. Yui collects
 * the beans of this type from its own context and from each plugin's; a plugin's id is qualified with the plugin's
 * ({@code guests} of {@code rooms} is {@code rooms:guests}), and while the plugin is stopped its check allows nobody.
 *
 * <pre>{@code
 * @Bean
 * public AnswererCheck guests(Rooms rooms) {
 *     return AnswererCheck.of("guests", (prompt, member) -> rooms.isGuest(Long.parseLong(prompt.getSubject()), member));
 * }
 * }</pre>
 */
public interface AnswererCheck {
	/**
	 * @return the check's id within its owner: lower-case letters, digits, {@code .} and {@code -}
	 */
	@NotNull String getId();

	/**
	 * @param prompt the prompt an answer of which was pressed
	 * @param member the id of the member who pressed it
	 * @return whether they may answer; when not, they read Yui's refusal and the prompt carries on
	 */
	boolean allows(@NotNull Prompt prompt, long member);

	/**
	 * @param id     the check's id within its owner
	 * @param allows whether a member, by id, may answer a prompt
	 * @return the check, to offer as a bean
	 */
	static @NotNull AnswererCheck of(@NotNull String id, @NotNull BiPredicate<Prompt, Long> allows) {
		return new AnswererCheck() {
			@Override
			public @NotNull String getId() {
				return id;
			}

			@Override
			public boolean allows(@NotNull Prompt prompt, long member) {
				return allows.test(prompt, member);
			}
		};
	}
}
