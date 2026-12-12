package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.assistant.chat.answer.Replier;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Hands every member's message in a server to the agents. Bots' and webhooks' messages are never answered, so agents
 * do not talk to each other, but they count for how quiet a channel was.
 */
@Component
@RequiredArgsConstructor
public class ChatListener extends ListenerAdapter {
	private final Addressing addressing;
	private final Replier replier;

	@Override
	public void onMessageReceived(@NotNull MessageReceivedEvent event) {
		if (!event.isFromGuild()) return;

		Duration quiet = addressing.spoke(event.getChannel().getIdLong());
		if (event.getAuthor().isBot() || event.isWebhookMessage()) return;

		replier.consider(event.getMessage(), quiet);
	}
}
