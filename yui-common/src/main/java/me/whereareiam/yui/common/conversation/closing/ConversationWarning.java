package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.conversation.OpenConversation;
import me.whereareiam.yui.common.message.ConversationMessages;
import me.whereareiam.yui.common.message.GeneratedConversationMessages;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The warning a conversation gets before it closes on its own, in the language of the first person it is for, with
 * Keep open. A warning that cannot be posted is logged; the conversation still closes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationWarning {
	/**
	 * The listener path of Keep open.
	 */
	static final String KEEP_OPEN = "conversation.keep-open";

	private static final ConversationMessages.Close MESSAGES = new GeneratedConversationMessages().close();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	/**
	 * Posts the warning.
	 *
	 * @param conversation the conversation that closes
	 * @param warn         how long before it closes
	 * @return the warning, or null when it could not be posted
	 */
	@NotNull CompletableFuture<@Nullable Message> post(@NotNull OpenConversation conversation, @NotNull Duration warn) {
		long reader = reader(conversation);

		return conversation.getChannel().sendMessageEmbeds(embeds.warning()
						.setTitle(texts.resolve(MESSAGES.title(), reader))
						.setDescription(texts.resolve(MESSAGES.description(warn.getSeconds()), reader))
						.build())
				.setComponents(ActionRow.of(interactions.createButton(ButtonStyle.SECONDARY, KEEP_OPEN,
						texts.resolve(MESSAGES.keepOpen(), reader))))
				.submit()
				.<@Nullable Message>thenApply(message -> message)
				.exceptionally(error -> {
					log.debug("[Conversations] Could not warn before closing {}", conversation.getChannel(), error);
					return null;
				});
	}

	/**
	 * Takes a posted warning away, once the close it warned of is called off.
	 *
	 * @param warning the warning, or null when none was posted
	 */
	void withdraw(@NotNull CompletableFuture<@Nullable Message> warning) {
		warning.thenAccept(message -> {
			if (message == null) return;

			message.delete().queue(null, error -> log.debug("[Conversations] Could not take back a close warning", error));
		});
	}

	private static long reader(OpenConversation conversation) {
		Map<Long, ConversationPart> people = conversation.getPeople();

		return people.entrySet().stream()
				.filter(person -> person.getValue().isCounted())
				.map(Map.Entry::getKey)
				.findFirst()
				.orElseGet(() -> people.keySet().iterator().next());
	}
}
