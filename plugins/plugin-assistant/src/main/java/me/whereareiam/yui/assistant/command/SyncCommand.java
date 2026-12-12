package me.whereareiam.yui.assistant.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Replies;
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
 * {@code /assistant sync <agent>}: fills an agent's knowledge anew from its sources, and says in a follow-up when it is
 * done.
 */
@Component
@RequiredArgsConstructor
public class SyncCommand {
	private static final CommandMessages.AssistantSync MESSAGES = new GeneratedCommandMessages().assistantSync();

	private final AgentRoster roster;
	private final Replies replies;

	@Definition("assistant-sync")
	@Command("assistant sync <agent>")
	public void onCommand(@NotNull Interaction interaction, @Argument("agent") @NotNull String name) {
		IReplyCallback reply = Objects.requireNonNull(interaction.getReplyCallback(), "replyCallback");
		Optional<RunningAgent> agent = roster.agent(name).filter(running -> running.getSandbox() != null);
		if (agent.isEmpty()) {
			replies.warning(reply, MESSAGES.unknown(name));
			return;
		}

		replies.info(reply, MESSAGES.filling(name));
		roster.refresh(agent.get()).whenComplete((filled, failure) -> {
			if (failure == null)
				replies.success(reply, MESSAGES.filled(name));
			else
				replies.error(reply, MESSAGES.failed(name, reason(failure)));
		});
	}

	private static String reason(Throwable failure) {
		Throwable root = failure;
		while (root.getCause() != null) root = root.getCause();

		return Objects.requireNonNullElse(root.getMessage(), root.getClass().getSimpleName());
	}
}
