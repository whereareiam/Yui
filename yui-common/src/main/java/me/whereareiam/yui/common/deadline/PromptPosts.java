package me.whereareiam.yui.common.deadline;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponent;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * What a prompt posts: its question as a warning with its answers under it, buttons and menus in their order, and its
 * reminders as information. What cannot be posted, its channel gone, is logged; the prompt still carries on.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PromptPosts {
	/**
	 * The listener path of an answer, whose key is {@code <answer>/<prompt key>}.
	 */
	static final String ANSWER = "prompt.answer";

	/**
	 * The listener path of a menu answer, whose key is {@code <answer>/<prompt key>} and whose options' values are their
	 * places.
	 */
	static final String CHOICE = "prompt.choice";

	/**
	 * The most rows of answers under a question, as Discord allows.
	 */
	static final int MOST_ROWS = 5;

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

	/**
	 * How the answers are laid out: buttons that follow one another share a row of up to five, and a menu takes a row
	 * of its own.
	 *
	 * @return the places of the answers in each row
	 */
	static @NotNull List<List<Integer>> rows(@NotNull List<Prompt.Answer> answers) {
		List<List<Integer>> rows = new ArrayList<>();
		List<Integer> buttons = new ArrayList<>();
		for (int index = 0; index < answers.size(); index++) {
			if (answers.get(index) instanceof Prompt.Answer.Button) {
				if (buttons.size() == ROW) buttons = row(rows, buttons);
				buttons.add(index);
				continue;
			}

			if (!buttons.isEmpty()) buttons = row(rows, buttons);
			rows.add(List.of(index));
		}
		if (!buttons.isEmpty()) rows.add(buttons);

		return rows;
	}

	private static List<Integer> row(List<List<Integer>> rows, List<Integer> buttons) {
		rows.add(buttons);

		return new ArrayList<>();
	}

	private List<ActionRow> answers(String key, List<Prompt.Answer> answers) {
		return rows(answers).stream()
				.map(row -> ActionRow.of(row.stream().map(index -> component(key, index, answers.get(index))).toList()))
				.toList();
	}

	private ActionRowChildComponent component(String key, int index, Prompt.Answer answer) {
		return switch (answer) {
			case Prompt.Answer.Button button ->
					interactions.createKeyedButton(ButtonStyle.SECONDARY, ANSWER, index + "/" + key, button.getLabel());
			case Prompt.Answer.Menu menu -> menu(key, index, menu);
		};
	}

	private StringSelectMenu menu(String key, int index, Prompt.Answer.Menu menu) {
		List<SelectOption> options = new ArrayList<>();
		for (int place = 0; place < menu.getOptions().size(); place++)
			options.add(SelectOption.of(menu.getOptions().get(place).getLabel(), Integer.toString(place)));

		return interactions.createKeyedStringSelectMenu(CHOICE, index + "/" + key)
				.setPlaceholder(menu.getPlaceholder())
				.addOptions(options)
				.build();
	}

	private @Nullable MessageChannel channel(Prompt prompt) {
		MessageChannel channel = jda.getChannelById(MessageChannel.class, prompt.getChannel());
		if (channel == null) log.info("[Prompts] The channel {} of {} is gone", prompt.getChannel(), prompt.getKey());

		return channel;
	}
}
