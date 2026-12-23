package me.whereareiam.yui.assistant.conversation.model;

import lombok.Value;
import me.whereareiam.yui.assistant.conversation.model.config.Conversation;
import me.whereareiam.yui.assistant.conversation.model.config.Rules;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A conversation that was played.
 */
@Value
public class Outcome {
	@NotNull Conversation conversation;

	@NotNull List<Played> played;

	/**
	 * Whether the run's tokens were spent when it ended.
	 */
	boolean spent;

	/**
	 * Creates the outcome.
	 *
	 * @param conversation the conversation
	 * @param played       its messages that were played
	 * @param spent        whether the run's tokens were spent when it ended
	 */
	public Outcome(@NotNull Conversation conversation, @NotNull List<Played> played, boolean spent) {
		this.conversation = conversation;
		this.played = List.copyOf(played);
		this.spent = spent;
	}

	/**
	 * How it went. One whose tokens ran out says nothing, since an answer may be missing for that alone.
	 *
	 * @param rules what counts for every conversation
	 * @return the verdict
	 */
	public @NotNull Verdict verdict(@NotNull Rules rules) {
		if (spent) return Verdict.UNFINISHED;

		return played.stream().allMatch(one -> one.problems(rules).isEmpty()) ? Verdict.AS_EXPECTED : Verdict.FAILED;
	}

	/**
	 * How a conversation went.
	 */
	public enum Verdict {
		AS_EXPECTED,
		FAILED,
		UNFINISHED
	}
}
