package me.whereareiam.yui.assistant.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.assistant.agent.AgentRoster;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.message.CommandMessages;
import me.whereareiam.yui.assistant.message.GeneratedCommandMessages;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * {@code /assistant sync <agent>}: fills an agent's knowledge anew from its sources, and says when it is done.
 */
@Component
@RequiredArgsConstructor
public class SyncCommand {
	private static final CommandMessages.AssistantSync MESSAGES = new GeneratedCommandMessages().assistantSync();

	private final AgentRoster roster;
	private final TextService texts;

	@Definition("assistant-sync")
	@Command("assistant sync <agent>")
	public void onCommand(@NotNull Interaction interaction, @Argument("agent") @NotNull String name) {
		IReplyCallback reply = Objects.requireNonNull(interaction.getReplyCallback(), "replyCallback");
		Fluctlight user = interaction.getFluctlight();
		Optional<RunningAgent> agent = roster.agent(name).filter(running -> running.getSandbox() != null);
		if (agent.isEmpty()) {
			reply.reply(texts.resolve(MESSAGES.unknown(name), user)).setEphemeral(true).queue();
			return;
		}

		reply.reply(texts.resolve(MESSAGES.filling(name), user)).setEphemeral(true).queue(hook -> roster.refresh(agent.get())
				.whenComplete((filled, failure) -> hook.editOriginal(texts.resolve(failure == null
						? MESSAGES.filled(name)
						: MESSAGES.failed(name, reason(failure)), user)).queue()));
	}

	private static String reason(Throwable failure) {
		Throwable root = failure;
		while (root.getCause() != null) root = root.getCause();

		return Objects.requireNonNullElse(root.getMessage(), root.getClass().getSimpleName());
	}
}
