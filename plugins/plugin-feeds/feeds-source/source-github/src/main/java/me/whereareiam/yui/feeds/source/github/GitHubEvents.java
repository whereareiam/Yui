package me.whereareiam.yui.feeds.source.github;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSender;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.github.model.GitHubPayload;
import me.whereareiam.yui.feeds.source.github.type.GitHubAction;
import me.whereareiam.yui.feeds.source.github.type.GitHubConclusion;
import me.whereareiam.yui.feeds.source.github.type.GitHubEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * Turns a GitHub webhook into Feeds' event, by GitHub's event name ({@code X-GitHub-Event}) and its action. What Feeds
 * has no kind for, such as a label added, gives none; so do a draft release, a push that deletes a branch or pushes only
 * a tag, and GitHub's {@code watch}, which it sends for a star beside {@code star}.
 */
@Component
@RequiredArgsConstructor
public class GitHubEvents {
	/**
	 * GitHub, with its logo.
	 */
	static final FeedSource SOURCE = FeedSource.builder()
			.key("github")
			.name("GitHub")
			.icon("https://avatars.githubusercontent.com/u/9919?s=256")
			.build();

	private static final String BRANCHES = "refs/heads/";

	private final @NotNull GitHubConversations conversations;

	/**
	 * @param event   the event, by GitHub's name
	 * @param payload its body
	 * @return the event, or empty when Feeds posts nothing of it
	 */
	public @NotNull Optional<FeedEvent> map(@NotNull GitHubEvent event, @NotNull GitHubPayload payload) {
		if (payload.getRepository() == null) return Optional.empty();

		return Optional.ofNullable(switch (event) {
			case RELEASE -> release(payload);
			case PUSH -> push(payload);
			case STAR -> star(payload);
			case FORK -> fork(payload);
			case WORKFLOW_RUN -> workflow(payload);
			default -> conversations.map(event, payload);
		});
	}

	/**
	 * @param payload a webhook's body, with its repository
	 * @param kind    the event's kind
	 * @param action  its action, or null for a kind without any
	 * @return the event's builder, with its source, project and sender
	 */
	static @NotNull FeedEvent.FeedEventBuilder base(
			@NotNull GitHubPayload payload,
			@NotNull EventKind kind,
			@Nullable EventAction action
	) {
		GitHubPayload.Repository repository = Objects.requireNonNull(payload.getRepository());
		FeedProject project = FeedProject.builder()
				.name(Objects.requireNonNullElse(repository.getFullName(), "?"))
				.url(Objects.requireNonNullElse(repository.getHtmlUrl(), "https://github.com"))
				.visibility(repository.isHidden() ? Visibility.PRIVATE : Visibility.PUBLIC)
				.homepage(repository.getHomepage() == null || repository.getHomepage().isBlank() ? null : repository.getHomepage())
				.defaultBranch(repository.getDefaultBranch())
				.build();

		return FeedEvent.builder()
				.source(SOURCE)
				.kind(kind)
				.action(action)
				.project(project)
				.sender(sender(payload.getSender()));
	}

	private static @Nullable FeedSender sender(GitHubPayload.@Nullable Account account) {
		if (account == null || account.login() == null) return null;

		return FeedSender.builder().name(account.login()).url(account.htmlUrl()).avatar(account.avatarUrl()).build();
	}

	// A star's subject is the repository itself, so its post links that.
	private static @Nullable FeedEvent star(GitHubPayload payload) {
		if (payload.getAction() != GitHubAction.CREATED) return null;

		FeedEvent.FeedEventBuilder star = base(payload, EventKind.STAR, null);

		return star.url(Objects.requireNonNull(payload.getRepository()).getHtmlUrl()).build();
	}

	private static @Nullable FeedEvent release(GitHubPayload payload) {
		GitHubPayload.Release release = payload.getRelease();
		if (release == null || release.isDraft() || payload.getAction() != GitHubAction.PUBLISHED) return null;

		String name = release.getName();
		boolean named = name != null && !name.isBlank() && !name.equals(release.getTagName());

		return base(payload, EventKind.RELEASE, release.isPrerelease() ? EventAction.PRERELEASED : EventAction.PUBLISHED)
				.reference(release.getTagName())
				.title(named ? name : null)
				.url(release.getHtmlUrl())
				.summary(release.getBody())
				.build();
	}

	// A force-push may bring no new commits, only a branch moved to another one; it is told all the same.
	private static @Nullable FeedEvent push(GitHubPayload payload) {
		String ref = payload.getRef();
		if (payload.isDeleted() || ref == null || !ref.startsWith(BRANCHES)) return null;
		if (payload.getCommits().isEmpty() && !payload.isForced()) return null;

		return base(payload, EventKind.PUSH, payload.isForced() ? EventAction.FORCED : EventAction.PUSHED)
				.branch(ref.substring(BRANCHES.length()))
				.head(payload.getAfter())
				.url(payload.getCompare())
				.commits(payload.getCommits().stream().map(GitHubEvents::commit).toList())
				.build();
	}

	private static FeedCommit commit(GitHubPayload.Commit commit) {
		GitHubPayload.Author author = commit.getAuthor();

		return FeedCommit.builder()
				.sha(Objects.requireNonNullElse(commit.getId(), ""))
				.message(Objects.requireNonNullElse(commit.getMessage(), ""))
				.url(Objects.requireNonNullElse(commit.getUrl(), ""))
				.author(author == null ? null : Objects.requireNonNullElse(author.username(), author.name()))
				.build();
	}

	private static @Nullable FeedEvent fork(GitHubPayload payload) {
		GitHubPayload.Repository fork = payload.getForkee();
		if (fork == null) return null;

		return base(payload, EventKind.FORK, null).title(fork.getFullName()).url(fork.getHtmlUrl()).build();
	}

	private static @Nullable FeedEvent workflow(GitHubPayload payload) {
		GitHubPayload.WorkflowRun run = payload.getWorkflowRun();
		if (run == null || payload.getAction() != GitHubAction.COMPLETED) return null;
		if (run.getConclusion() != GitHubConclusion.FAILURE && run.getConclusion() != GitHubConclusion.TIMED_OUT) return null;

		return base(payload, EventKind.WORKFLOW_FAILED, null)
				.title(run.getName())
				.url(run.getHtmlUrl())
				.branch(run.getHeadBranch())
				.build();
	}
}
