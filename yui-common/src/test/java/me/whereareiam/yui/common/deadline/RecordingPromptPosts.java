package me.whereareiam.yui.common.deadline;

import lombok.Getter;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.service.IdleInteractionService;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.mock;

/**
 * What prompts post, noted instead of sent to Discord: each question is posted as the message {@link #MESSAGE}.
 */
@Getter
final class RecordingPromptPosts extends PromptPosts {
	/**
	 * The message every question is posted as.
	 */
	static final long MESSAGE = 7L;

	private final List<Prompt.Question> questions = new ArrayList<>();
	private final List<Prompt.Reminder> reminders = new ArrayList<>();
	private final List<Long> withdrawn = new ArrayList<>();

	RecordingPromptPosts() {
		super(mock(JDA.class), new PlainEmbeds(), new IdleInteractionService());
	}

	@Override
	@NotNull CompletableFuture<@Nullable Long> question(@NotNull Prompt prompt, Prompt.@NotNull Question question) {
		questions.add(question);

		return CompletableFuture.completedFuture(MESSAGE);
	}

	@Override
	void reminder(@NotNull Prompt prompt, Prompt.@NotNull Reminder reminder) {
		reminders.add(reminder);
	}

	@Override
	void withdraw(long channel, long message) {
		withdrawn.add(message);
	}
}
