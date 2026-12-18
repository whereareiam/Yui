package me.whereareiam.yui.feeds.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/posts.yml}: the titles of the posts of each kind of event, short phrases as GitHub's own
 * posts in Discord have them, and the lines of a push. Posts are in the server's language, since everyone in a channel
 * reads them. A {@code subject} is how the service refers to what happened and its title, such as
 * {@code #42 Add feeds}.
 */
@Messages("feeds.posts")
public interface PostMessages {
	@NotNull Release release();

	@NotNull Announcement announcement();

	@NotNull Push push();

	@NotNull PullRequest pullRequest();

	@NotNull Issue issue();

	@NotNull Comment comment();

	/**
	 * @param project the repository's full name, such as {@code whereareiam/Yui}
	 * @return the title of a new star
	 */
	@Default("[{project}] New star added")
	@NotNull Message star(@NotNull String project);

	/**
	 * @param project the repository's full name
	 * @param fork the fork's full name
	 * @return the title of a new fork
	 */
	@Default("[{project}] Fork created: {fork}")
	@NotNull Message fork(@NotNull String project, @NotNull String fork);

	/**
	 * @param project the repository's full name
	 * @return the title of a new watcher
	 */
	@Default("[{project}] New watcher added")
	@NotNull Message watch(@NotNull String project);

	@NotNull Discussion discussion();

	/**
	 * @param subject the workflow's name
	 * @return the title of a failed workflow run
	 */
	@Default("Workflow failed: {subject}")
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
	@Default("{subject}")
	@NotNull Message entry(@NotNull String subject);

	interface Release {
		@Default("New release: {subject}")
		@NotNull Message published(@NotNull String subject);

		@Default("New pre-release: {subject}")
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

	/**
	 * A push: its title, by the repository's own name, without its owner, and the branch, and its lines.
	 */
	interface Push {
		/**
		 * @param repository the repository's own name
		 * @param branch     the branch the commits were pushed to
		 * @param count      how many commits were pushed
		 * @return the title of a push
		 */
		@Default("[{repository}:{branch}] {count, plural, one {# new commit} other {# new commits}}")
		@NotNull Message pushed(@NotNull String repository, @NotNull String branch, long count);

		/**
		 * @param branch the branch
		 * @param head   the commit it points to now, shortened
		 * @return the title of a force-push
		 */
		@Default("Branch {branch} was force-pushed to `{head}`")
		@NotNull Message forced(@NotNull String branch, @NotNull String head);

		/**
		 * @param sha     the commit's id, shortened
		 * @param url     where the commit is
		 * @param message the first line of its message, cut as GitHub cuts it
		 * @param author  who wrote it
		 * @return one line of a push, its id linking the commit
		 */
		@Default("[`{sha}`]({url}) {message} - {author}")
		@NotNull Message commit(@NotNull String sha, @NotNull String url, @NotNull String message, @NotNull String author);

		/**
		 * @param count how many commits of the push the post leaves out
		 * @return the line after the commits it shows
		 */
		@Default("… and {count, plural, one {# more commit} other {# more commits}}")
		@NotNull Message more(long count);
	}

	interface PullRequest {
		@Default("Pull request opened: {subject}")
		@NotNull Message opened(@NotNull String subject);

		@Default("Pull request closed: {subject}")
		@NotNull Message closed(@NotNull String subject);

		@Default("Pull request reopened: {subject}")
		@NotNull Message reopened(@NotNull String subject);

		/**
		 * @param subject the pull request
		 * @return the title of a pull request merged into the project's default branch, or one the source does not name
		 */
		@Default("Pull request merged: {subject}")
		@NotNull Message merged(@NotNull String subject);

		/**
		 * @param subject the pull request
		 * @param base    the branch it was merged into, not the project's default one
		 * @return the title of a merged pull request
		 */
		@Default("Pull request merged into {base}: {subject}")
		@NotNull Message mergedInto(@NotNull String subject, @NotNull String base);

		@Default("Pull request approved: {subject}")
		@NotNull Message approved(@NotNull String subject);

		@Default("Changes requested on pull request {subject}")
		@NotNull Message changesRequested(@NotNull String subject);

		@Default("New review on pull request {subject}")
		@NotNull Message reviewed(@NotNull String subject);
	}

	interface Issue {
		@Default("Issue opened: {subject}")
		@NotNull Message opened(@NotNull String subject);

		@Default("Issue closed: {subject}")
		@NotNull Message closed(@NotNull String subject);

		@Default("Issue reopened: {subject}")
		@NotNull Message reopened(@NotNull String subject);
	}

	/**
	 * A comment, by what it is on: a {@code reference} is how the service refers to it, {@code #42}, and a
	 * {@code title} its title.
	 */
	interface Comment {
		@Default("New comment on issue {reference}: {title}")
		@NotNull Message issue(@NotNull String reference, @NotNull String title);

		@Default("New comment on pull request {reference}: {title}")
		@NotNull Message pullRequest(@NotNull String reference, @NotNull String title);

		@Default("New comment on discussion {reference}: {title}")
		@NotNull Message discussion(@NotNull String reference, @NotNull String title);

		/**
		 * @param reference the commit's id, shortened
		 * @return the title of a comment on a commit
		 */
		@Default("New comment on commit `{reference}`")
		@NotNull Message commit(@NotNull String reference);
	}

	interface Discussion {
		@Default("New discussion: {subject}")
		@NotNull Message created(@NotNull String subject);

		@Default("Discussion answered: {subject}")
		@NotNull Message answered(@NotNull String subject);
	}
}
