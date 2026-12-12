package me.whereareiam.yui.api.component;

import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Who may use a button or menu. A component carries it in its
 * {@link me.whereareiam.yui.api.model.ComponentAttributes}, set with {@code onlyFor}, and Yui asks it before the
 * component's listener runs: whoever it does not allow reads Yui's one refusal, in a reply only they see, and the
 * listener is not called.
 *
 * <pre>{@code
 * ComponentAttributes attributes = ComponentAttributes.builder()
 *         .put(JourneyKeys.SESSION_ID, session)
 *         .onlyFor(member.getId())
 *         .build();
 * }</pre>
 */
@FunctionalInterface
public interface ComponentCheck {
	/**
	 * @param event the use of the component
	 * @return whether the one who used it may
	 */
	boolean allows(@NotNull GenericComponentInteractionCreateEvent event);

	/**
	 * @param user the id of the only user who may use the component
	 * @return a check that allows that user alone
	 */
	static @NotNull ComponentCheck user(long user) {
		return event -> event.getUser().getIdLong() == user;
	}
}
