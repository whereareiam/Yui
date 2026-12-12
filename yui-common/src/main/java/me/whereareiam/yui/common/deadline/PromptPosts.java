package me.whereareiam.yui.common.deadline;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * What a prompt posts: its question as a warning with its answers as buttons under it, and its reminders as
 * information. What cannot be posted, its channel gone, is logged; the prompt still carries on.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PromptPosts {
	/**
	 * The listener path of an answer, whose key is {@code <answer>/<prompt key>}.
	 */
	static final String ANSWER = "prompt.answer";

	private static final int ROW = 5;

	private final @NotNull JDA jda;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	/**
	 * Posts the question.
	 *
	 * @return the question's message, or null when it could not be posted
	 */
	@NotNull CompletableFuture<@Nullable Long> question(@NotNull Prompt prompt, Prompt.@NotNull Question question) {
		MessageChannel channel = channel(prompt);
		if (channel == null) return CompletableFuture.completedFuture(null);

		return channel.sendMessageEmbeds(embeds.warning().setTitle(question.getTitle()).setDescription(question.getDescription()).build())
				.setComponents(answers(prompt.getKey(), question.getAnswers()))
				.submit()
				.<@Nullable Long>thenApply(message -> message.getIdLong())
				.exceptionally(error -> {
					log.debug("[Prompts] Could not ask {} in {}", prompt.getKey(), prompt.getChannel(), error);
					return null;
				});
	}

	/**
	 * Posts a reminder.
	 */
	void reminder(@NotNull Prompt prompt, Prompt.@NotNull Reminder reminder) {
		MessageChannel channel = channel(prompt);
		if (channel == null) return;

		channel.sendMessageEmbeds(embeds.info().setTitle(reminder.getTitle()).setDescription(reminder.getDescription()).build())
				.queue(null, error -> log.debug("[Prompts] Could not remind of {} in {}", prompt.getKey(), prompt.getChannel(), error));
	}

	/**
	 * Takes a question back.
	 */
	void withdraw(long channel, long message) {
		MessageChannel found = jda.getChannelById(MessageChannel.class, channel);
		if (found == null) return;

		found.deleteMessageById(message).queue(null, error -> log.debug("[Prompts] Could not take back a question in {}", channel, error));
	}

	private List<ActionRow> answers(String key, List<Prompt.Answer> answers) {
		List<Button> buttons = new ArrayList<>();
		for (int index = 0; index < answers.size(); index++)
			buttons.add(interactions.createKeyedButton(ButtonStyle.SECONDARY, ANSWER, index + "/" + key, answers.get(index).getLabel()));

		List<ActionRow> rows = new ArrayList<>();
		for (int from = 0; from < buttons.size(); from += ROW)
			rows.add(ActionRow.of(buttons.subList(from, Math.min(buttons.size(), from + ROW))));

		return rows;
	}

	private @Nullable MessageChannel channel(Prompt prompt) {
		MessageChannel channel = jda.getChannelById(MessageChannel.class, prompt.getChannel());
		if (channel == null) log.info("[Prompts] The channel {} of {} is gone", prompt.getChannel(), prompt.getKey());

		return channel;
	}
}
