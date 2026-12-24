package me.whereareiam.yui.identica.login;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.identica.account.Outcomes;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.entity.LoginQuestionEntity;
import me.whereareiam.yui.identica.look.LoginLook;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Takes a member's Yes or No to the instance that asked, and says in the question what came of it.
 */
@Component
@RequiredArgsConstructor
public class LoginAnswers {
	private final @NotNull WaitingQuestions waiting;
	private final @NotNull Networks networks;
	private final @NotNull LoginLook look;
	private final @NotNull Outcomes outcomes;
	private final @NotNull InteractionService interactions;

	@ComponentListener(LoginLook.ANSWER)
	public void onAnswer(@NotNull ButtonInteractionEvent event) {
		String key = String.valueOf(interactions.getKey(event));
		boolean allow = key.startsWith(LoginLook.YES);
		String id = key.substring(key.indexOf('.') + 1);
		long member = event.getUser().getIdLong();

		event.deferEdit().queue();
		waiting.answer(id, member).ifPresentOrElse(question -> answer(event, question, id, allow), () -> {
			// A second press while the first is on its way changes nothing.
			if (!waiting.isAnswering(id)) event.getHook().editOriginal(look.expired(member)).queue();
		});
	}

	private void answer(ButtonInteractionEvent event, LoginQuestionEntity question, String id, boolean allow) {
		BotRequest request = BotRequest.of(BotAction.LOGIN_ANSWER, question.getUserId())
				.with("question", question.getQuestion())
				.with("allow", allow);

		networks.ask(question.getNetwork(), question.getInstance(), request).thenAccept(result -> {
			switch (result.getStatus()) {
				case OK -> {
					event.getHook().editOriginal(look.answered(question, allow)).queue();
					waiting.remove(id);
				}
				case NOT_WAITING -> {
					event.getHook().editOriginal(look.expired(question.getUserId())).queue();
					waiting.remove(id);
				}
				default -> {
					waiting.release(id);
					outcomes.tell(event, question.getNetwork(), result.getStatus());
				}
			}
		});
	}
}
