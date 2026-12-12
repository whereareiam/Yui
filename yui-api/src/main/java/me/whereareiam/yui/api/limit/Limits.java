package me.whereareiam.yui.api.limit;

import org.jetbrains.annotations.NotNull;

/**
 * Cooldowns and quotas, each kept by subject (a member, a channel) and by its {@link Limit}'s bucket: how many uses a
 * window allows, and when the next may come. A limit Yui must remember over a restart is stored, in the database
 * where Yui has one; the others are kept in memory.
 *
 * <pre>{@code
 * Limit questions = Limit.quota("assistant:questions", 20, Duration.ofDays(1)).stored();
 * if (limits.take(questions, member) instanceof Allowance.Waiting waiting) {
 *     replies.warning(event, MESSAGES.tooMany(waiting.getUntil()));
 *     return;
 * }
 * }</pre>
 */
public interface Limits {
	/**
	 * Says whether the subject may use the bucket now, without using it, such as before something that counts as a
	 * use only when it ends.
	 *
	 * @param limit   the limit
	 * @param subject a member's or channel's id
	 * @return whether a use is allowed now, or until when it is not
	 */
	@NotNull Allowance check(@NotNull Limit limit, long subject);

	/**
	 * Uses the bucket once for the subject, when the limit allows it now. A use that is not allowed changes nothing.
	 *
	 * @param limit   the limit
	 * @param subject a member's or channel's id
	 * @return whether the use was allowed and counted, or until when it is not
	 */
	@NotNull Allowance take(@NotNull Limit limit, long subject);
}
