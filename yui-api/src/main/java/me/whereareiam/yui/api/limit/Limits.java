package me.whereareiam.yui.api.limit;

import org.jetbrains.annotations.NotNull;

/**
 * Cooldowns and quotas, each kept by {@link Subject} (a member, or a subject everyone shares) and by its
 * {@link Limit}'s bucket: how much a window allows, how much was taken of it, and when the next take may come. A limit
 * Yui must remember over a restart is stored, in the database where Yui has one; the others are kept in memory.
 *
 * <p>A take counts one use, or an amount, such as the tokens an answer took. It is allowed while anything of the
 * window is left, and counts its whole amount, so the last take of a window may go past the limit's amount: a caller
 * that learns the amount only afterwards checks before and takes after.
 *
 * <pre>{@code
 * Limit questions = Limit.quota("assistant:questions", 20, Duration.ofDays(1)).stored();
 * if (limits.take(questions, Subject.member(user.getIdLong())) instanceof Allowance.Waiting waiting) {
 *     replies.warning(event, MESSAGES.tooMany(waiting.secondsLeft(clock.instant())));
 *     return;
 * }
 * }</pre>
 */
public interface Limits {
	/**
	 * Says whether anything of the bucket is left for the subject now, without taking it, such as before something
	 * that counts only when it ends.
	 *
	 * @param limit   the limit
	 * @param subject whose window it is
	 * @return whether a take is allowed now, or until when it is not
	 */
	@NotNull Allowance check(@NotNull Limit limit, @NotNull Subject subject);

	/**
	 * Takes one use of the bucket for the subject, when anything of it is left now. A take that is not allowed changes
	 * nothing.
	 *
	 * @param limit   the limit
	 * @param subject whose window it is
	 * @return whether the take was allowed and counted, or until when it is not
	 */
	default @NotNull Allowance take(@NotNull Limit limit, @NotNull Subject subject) {
		return take(limit, subject, 1);
	}

	/**
	 * Takes an amount of the bucket for the subject, when anything of it is left now; the whole amount counts, even
	 * past what the window allows. A take that is not allowed changes nothing.
	 *
	 * @param limit   the limit
	 * @param subject whose window it is
	 * @param amount  how much to take, at least one
	 * @return whether the take was allowed and counted, or until when it is not
	 * @throws IllegalArgumentException when the amount is not positive
	 */
	@NotNull Allowance take(@NotNull Limit limit, @NotNull Subject subject, long amount);
}
