package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.assistant.agent.AgentRoster;
import me.whereareiam.yui.assistant.chat.answer.Replier;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Hands every member's message in a server to the agents: off Discord's thread, it finds the agent that answers it, if
 * any, and has it answered. Bots' and webhooks' messages are never answered, so agents do not talk to each other, but
 * they count for how quiet a channel was.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatListener extends ListenerAdapter {
	private final Scheduler scheduler;
	private final AgentRoster roster;
	private final Addressing addressing;
	private final Replier replier;

	@Override
	public void onMessageReceived(@NotNull MessageReceivedEvent event) {
		if (!event.isFromGuild()) return;

		Duration quiet = addressing.spoke(event.getChannel().getIdLong());
		if (event.getAuthor().isBot() || event.isWebhookMessage()) return;

		consider(event.getMessage(), quiet);
	}

	private void consider(Message message, Duration quiet) {
		scheduler.run("consider a message", () -> addressing.of(message, roster.agents(), quiet)
				.thenAccept(found -> found.ifPresent(address -> scheduler.run("answer a message",
						() -> replier.answer(message, address, quiet))))
				.exceptionally(failure -> {
					log.warn("[Assistant] Could not tell who answers a message", failure);
					return null;
				}));
	}
}
