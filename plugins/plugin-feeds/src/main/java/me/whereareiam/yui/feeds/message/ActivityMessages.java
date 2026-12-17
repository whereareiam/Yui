package me.whereareiam.yui.feeds.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * The actions in posts headed by the sender. The project and branch precede the action in the title.
 */
@Messages("feeds.activity")
public interface ActivityMessages {
	@Default("{count, plural, one {# new commit} other {# new commits}}")
	@NotNull Message push(long count);

	@Default("Opened PR {subject}")
	@NotNull Message openedPr(@NotNull String subject);

	@Default("Closed PR {subject}")
	@NotNull Message closedPr(@NotNull String subject);

	@Default("Reopened PR {subject}")
	@NotNull Message reopenedPr(@NotNull String subject);

	@Default("Merged PR {subject}")
	@NotNull Message mergedPr(@NotNull String subject);

	@Default("Approved PR {subject}")
	@NotNull Message approvedPr(@NotNull String subject);

	@Default("Requested changes to PR {subject}")
	@NotNull Message changesRequested(@NotNull String subject);

	@Default("Reviewed PR {subject}")
	@NotNull Message reviewedPr(@NotNull String subject);

	@Default("Opened issue {subject}")
	@NotNull Message openedIssue(@NotNull String subject);

	@Default("Closed issue {subject}")
	@NotNull Message closedIssue(@NotNull String subject);

	@Default("Reopened issue {subject}")
	@NotNull Message reopenedIssue(@NotNull String subject);

	@Default("Started discussion {subject}")
	@NotNull Message startedDiscussion(@NotNull String subject);

	@Default("Answered discussion {subject}")
	@NotNull Message answeredDiscussion(@NotNull String subject);

	@Default("Commented on {subject}")
	@NotNull Message comment(@NotNull String subject);

	@Default("Starred the project")
	@NotNull Message star();

	@Default("Forked the project")
	@NotNull Message fork();

	@Default("Started watching the project")
	@NotNull Message watch();

	@Default("{subject} failed")
	@NotNull Message failed(@NotNull String subject);

	@Default("Released {subject}")
	@NotNull Message released(@NotNull String subject);

	@Default("Pre-released {subject}")
	@NotNull Message prereleased(@NotNull String subject);

	@Default("{subject}")
	@NotNull Message entry(@NotNull String subject);

	@Default("`{head}` → `{base}`")
	@NotNull Message branches(@NotNull String head, @NotNull String base);

	@Default("Into `{base}`")
	@NotNull Message into(@NotNull String base);
}
