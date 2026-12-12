package me.whereareiam.yui.common.service.interaction;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.component.ComponentCheck;
import me.whereareiam.yui.api.message.Replies;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Who may use a component: the {@link ComponentCheck} its attributes carry, if any. Whoever it does not allow reads
 * the one refusal of {@code interactions.yml}, in a reply only they see; a listener that keeps who may use its
 * component itself refuses with the same.
 */
@Component
@RequiredArgsConstructor
public class ComponentAccess {
	private static final InteractionMessages MESSAGES = new GeneratedInteractionMessages();

	private final @NotNull ComponentBindings bindings;
	private final @NotNull Replies replies;

	/**
	 * @param event the use of a component
	 * @return whether its listener may hear it; when not, the user was refused
	 */
	boolean admits(@NotNull GenericComponentInteractionCreateEvent event) {
		Optional<ComponentCheck> check = bindings.attributes(event.getComponentId()).check();
		if (check.isEmpty() || check.get().allows(event)) return true;

		refuse(event);

		return false;
	}

	/**
	 * Refuses someone the use of a component: the one refusal, in a reply only they see. For a listener that keeps who
	 * may use its component itself, such as a prompt's answers, which outlive a restart.
	 *
	 * @param interaction the use of the component, not answered yet
	 */
	public void refuse(@NotNull IReplyCallback interaction) {
		replies.warning(interaction, MESSAGES.refused());
	}
}
