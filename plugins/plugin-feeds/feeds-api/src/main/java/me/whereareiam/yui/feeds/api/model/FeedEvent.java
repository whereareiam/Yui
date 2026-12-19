package me.whereareiam.yui.feeds.api.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * One thing that happened at an outside service, as a source hands it to Feeds: what kind of thing, in which project,
 * by whom, and what its post shows and links.
 *
 * <pre>{@code
 * FeedEvent.builder()
 *         .source(FeedSource.builder().key("github").name("GitHub").build())
 *         .kind(EventKind.PULL_REQUEST)
 *         .action(EventAction.MERGED)
 *         .project(FeedProject.builder().name("whereareiam/Yui").url(repository).visibility(Visibility.PUBLIC).build())
 *         .sender(FeedSender.builder().name("whereareiam").build())
 *         .title("Add feeds")
 *         .reference("#42")
 *         .url(pullRequest)
 *         .build();
 * }</pre>
 */
@Getter
@Builder(toBuilder = true)
public final class FeedEvent {
	private final @NotNull FeedSource source;
	private final @NotNull EventKind kind;
	/**
	 * What happened, one of the kind's {@link EventKind#getActions() actions}; {@code null} for a kind without any.
	 * {@link me.whereareiam.yui.feeds.api.FeedPublisher} refuses an event of another.
	 */
	private final @Nullable EventAction action;
	private final @NotNull FeedProject project;
	/**
	 * Who did it; null when the source does not know.
	 */
	private final @Nullable FeedSender sender;
	/**
	 * The subject's title: a pull request's, a release's name, an entry's headline.
	 */
	private final @Nullable String title;
	/**
	 * How the service refers to the subject, shown before its title: {@code #42}, {@code v1.2.0}.
	 */
	private final @Nullable String reference;
	/**
	 * Where the subject is, which the post links.
	 */
	private final @Nullable String url;
	/**
	 * What the subject says, such as a release's notes, in the service's Markdown or HTML; the post shows a short plain
	 * excerpt of it.
	 */
	private final @Nullable String summary;
	/**
	 * How the service refers to the release before this one, such as {@code v1.1.0}: for a release the last release
	 * before it, pre-releases left out, and for a pre-release the last one before it of either kind; null for another
	 * kind, or when the source does not know it.
	 */
	private final @Nullable String previous;
	/**
	 * Where the changes since {@link #previous} are, such as a comparison of the two tags; null when there is no
	 * previous release or the service shows no such page.
	 */
	private final @Nullable String changes;
	/**
	 * The branch pushed to, the one a workflow ran on, or a pull request's own.
	 */
	private final @Nullable String branch;
	/**
	 * The branch a pull request merges into; null for another kind, or when the source does not know it.
	 */
	private final @Nullable String base;
	/**
	 * The commit a branch points to after a push; null for another kind, or when the source does not tell.
	 */
	private final @Nullable String head;
	/**
	 * The labels of an issue, a pull request or a discussion, by name; none for another kind, or when it has none.
	 */
	@Singular
	private final @NotNull List<String> labels;
	/**
	 * The commits of a push, oldest first; none for another kind.
	 */
	@Singular
	private final @NotNull List<FeedCommit> commits;
	/**
	 * What the service told about it, by the dotted path of each value in what it sent ({@code issue.milestone.title}),
	 * which an embed inserts under the source's key: {@code {github.issue.milestone.title}}. A list of values is one
	 * text, joined with {@code , }; none when the source tells nothing more.
	 */
	@Singular
	private final @NotNull Map<String, String> details;

	/**
	 * @return the name of who did it, which {@code feeds:sender} and the ignored senders match, or null when the source
	 * does not know
	 */
	public @Nullable String senderName() {
		return sender == null ? null : sender.getName();
	}
}
