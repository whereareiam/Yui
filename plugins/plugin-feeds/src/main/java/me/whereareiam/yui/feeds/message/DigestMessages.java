package me.whereareiam.yui.feeds.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/digests.yml}: the lines of a digest, one for each kind it sums up in a project. The
 * {@code names} are who did it, the first few of them.
 */
@Messages("feeds.digests")
public interface DigestMessages {
	@Default("⭐ {count, plural, one {# new star} other {# new stars}}: {names}")
	@NotNull Message stars(long count, @NotNull Message names);

	@Default("🍴 {count, plural, one {# new fork} other {# new forks}}: {names}")
	@NotNull Message forks(long count, @NotNull Message names);

	@Default("👀 {count, plural, one {# new watcher} other {# new watchers}}: {names}")
	@NotNull Message watchers(long count, @NotNull Message names);

	/**
	 * @param names the first few who did it
	 * @param more  how many others did
	 * @return the names, when more did it than a line shows
	 */
	@Default("{names} and {more, plural, one {# other} other {# others}}")
	@NotNull Message moreNames(@NotNull String names, long more);

	/**
	 * @param names everyone who did it
	 * @return the names, when a line shows them all
	 */
	@Default("{names}")
	@NotNull Message names(@NotNull String names);
}
