package me.whereareiam.yui.feeds.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/posts.yml}: the titles of the posts of each kind of event, and the lines of a push. Posts are
 * in the server's language, since everyone in a channel reads them. A {@code subject} is how the service refers to
 * what happened and its title, such as {@code #42 Add feeds}.
 */
@Messages("feeds.posts")
public interface PostMessages {
	@NotNull Release release();

	@NotNull Announcement announcement();

	/**
	 * @param count  how many commits were pushed
	 * @param branch the branch they were pushed to
	 * @return the title of a push
	 */
	@Default("📦 {count, plural, one {# new commit} other {# new commits}} on {branch}")
	@NotNull Message push(long count, @NotNull String branch);

	/**
	 * @param sha     the commit's id, shortened
	 * @param url     where the commit is
	 * @param message the first line of its message
	 * @param author  who wrote it
	 * @return one line of a push, its id linking the commit
	 */
	@Default("[`{sha}`]({url}) {message} · {author}")
	@NotNull Message commit(@NotNull String sha, @NotNull String url, @NotNull String message, @NotNull String author);

	/**
	 * @param count how many commits of the push the post leaves out
	 * @return the line after the commits it shows
	 */
	@Default("… and {count, plural, one {# more commit} other {# more commits}}")
	@NotNull Message moreCommits(long count);

	@Default("[`{sha}`]({url}) {message}")
	@NotNull Message commitBySender(@NotNull String sha, @NotNull String url, @NotNull String message);

	@NotNull PullRequest pullRequest();

	@NotNull Issue issue();

	/**
	 * @param subject what was commented on
	 * @return the title of a comment
	 */
	@Default("💬 Commented on {subject}")
	@NotNull Message comment(@NotNull String subject);

	@Default("⭐ Starred the project")
	@NotNull Message star();

	@Default("🍴 Forked the project")
	@NotNull Message fork();

	@Default("👀 Started watching the project")
	@NotNull Message watch();

	@NotNull Discussion discussion();

	/**
	 * @param subject the workflow's name
	 * @return the title of a failed workflow run
	 */
	@Default("🔥 {subject} failed")
	@NotNull Message workflowFailed(@NotNull String subject);

	/**
	 * @param branch the branch it ran on
	 * @return the description of a failed workflow run
	 */
	@Default("on {branch}")
	@NotNull Message workflowBranch(@NotNull String branch);

	/**
	 * @param subject the entry's headline
	 * @return the title of a news feed's entry
	 */
	@Default("📰 {subject}")
	@NotNull Message entry(@NotNull String subject);

	interface Release {
		@Default("🚀 Released {subject}")
		@NotNull Message published(@NotNull String subject);

		@Default("🧪 Pre-released {subject}")
		@NotNull Message prereleased(@NotNull String subject);
	}

	/**
	 * A release posted as an announcement: its heading, when the release notes open with none of their own, and its
	 * buttons. A {@code project} is the project's own name, the repository's without its owner.
	 */
	interface Announcement {
		@Default("# 🚀 {project} {subject}")
		@NotNull Message published(@NotNull String project, @NotNull String subject);

		@Default("# 🧪 {project} {subject}")
		@NotNull Message prereleased(@NotNull String project, @NotNull String subject);

		@Default("Download")
		@NotNull Message download();

		@Default("Changes since {previous}")
		@NotNull Message changes(@NotNull String previous);

		@Default("Release notes")
		@NotNull Message notes();
	}

	interface PullRequest {
		@Default("🔀 Opened {subject}")
		@NotNull Message opened(@NotNull String subject);

		@Default("🚫 Closed {subject}")
		@NotNull Message closed(@NotNull String subject);

		@Default("🔁 Reopened {subject}")
		@NotNull Message reopened(@NotNull String subject);

		/**
		 * @param reference how the service refers to the pull request, {@code #42}
		 * @return the title of a merged pull request whose target branch is not known; its own title is the post's text
		 */
		@Default("🟣 Merged {reference}")
		@NotNull Message merged(@NotNull String reference);

		/**
		 * @param reference how the service refers to the pull request, {@code #42}
		 * @param base      the branch it was merged into
		 * @return the title of a merged pull request; its own title is the post's text
		 */
		@Default("🟣 Merged {reference} into {base}")
		@NotNull Message mergedInto(@NotNull String reference, @NotNull String base);

		/**
		 * @param head the pull request's own branch
		 * @param base the branch it merges into
		 * @return the branches a merged pull request's footer shows after who merged it
		 */
		@Default("{head} → {base}")
		@NotNull Message branches(@NotNull String head, @NotNull String base);

		@Default("✅ Approved {subject}")
		@NotNull Message approved(@NotNull String subject);

		@Default("✏️ Asked for changes to {subject}")
		@NotNull Message changesRequested(@NotNull String subject);

		@Default("💬 Reviewed {subject}")
		@NotNull Message reviewed(@NotNull String subject);
	}

	interface Issue {
		@Default("🐛 Opened issue {subject}")
		@NotNull Message opened(@NotNull String subject);

		@Default("✔️ Closed issue {subject}")
		@NotNull Message closed(@NotNull String subject);

		@Default("🔁 Reopened issue {subject}")
		@NotNull Message reopened(@NotNull String subject);
	}

	interface Discussion {
		@Default("🗨️ Started the discussion {subject}")
		@NotNull Message created(@NotNull String subject);

		@Default("✅ Answered {subject}")
		@NotNull Message answered(@NotNull String subject);
	}
}
