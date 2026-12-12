package me.whereareiam.yui.common.deadline;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.service.interaction.ComponentAccess;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * An answer pressed under a prompt's question. Its button carries {@code <answer>/<prompt key>}, so it is heard after
 * a restart too; one of a prompt that ended changes nothing. Who may answer is kept with the prompt rather than with
 * the button, so whoever is not among its answerers reads Yui's one refusal here.
 */
@Component
@RequiredArgsConstructor
public class PromptAnswers {
	private final @NotNull InteractionService interactions;
	private final @NotNull DefaultPrompts prompts;
	private final @NotNull ComponentAccess access;

	@ComponentListener(PromptPosts.ANSWER)
	public void onAnswer(@NotNull ButtonInteractionEvent event) {
		if (press(event) == DefaultPrompts.Press.REFUSED) access.refuse(event);
		else event.deferEdit().queue();
	}

	private DefaultPrompts.Press press(ButtonInteractionEvent event) {
		String key = interactions.getKey(event);
		int slash = key == null ? -1 : key.indexOf('/');
		if (slash <= 0) return DefaultPrompts.Press.ENDED;

		return prompts.answered(key.substring(slash + 1), Integer.parseInt(key.substring(0, slash)), event.getUser().getIdLong());
	}
}
