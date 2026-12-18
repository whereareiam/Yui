package me.whereareiam.yui.feeds.source.forgejo;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSender;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.forgejo.model.ForgejoPayload;
import me.whereareiam.yui.feeds.source.forgejo.type.ForgejoAction;
import me.whereareiam.yui.feeds.source.forgejo.type.ForgejoEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * Turns a Forgejo webhook into Feeds' event, by Forgejo's event name ({@code X-Forgejo-Event}) and its action. Forgejo
 * sends no event for a star or a watch; what Feeds has no kind for, a draft release and a push that deletes a branch or
 * pushes only a tag give none.
 */
@Component
@RequiredArgsConstructor
public class ForgejoEvents {
	/**
	 * Forgejo. Its logo is an SVG, which Discord cannot show as an avatar, so it has none.
	 */
	static final FeedSource SOURCE = FeedSource.builder().key("forgejo").name("Forgejo").build();

	private static final String BRANCHES = "refs/heads/";

	private final @NotNull ForgejoConversations conversations;

	/**
	 * @param event   the event, by Forgejo's name
	 * @param payload its body
	 * @return the event, or empty when Feeds posts nothing of it
	 */
	public @NotNull Optional<FeedEvent> map(@NotNull ForgejoEvent event, @NotNull ForgejoPayload payload) {
		if (event == ForgejoEvent.ACTION_RUN_FAILURE) return Optional.ofNullable(runFailed(payload));
		if (payload.getRepository() == null) return Optional.empty();

		return Optional.ofNullable(switch (event) {
			case RELEASE -> release(payload);
			case PUSH -> push(payload);
			case FORK -> fork(payload);
			default -> conversations.map(event, payload);
		});
	}

	/**
	 * @param repository the repository it happened in
	 * @param sender     who did it, or null
	 * @param kind       the event's kind
	 * @param action     its action, or null for a kind without any
	 * @return the event's builder, with its source, project and sender
	 */
	static @NotNull FeedEvent.FeedEventBuilder base(
			@NotNull ForgejoPayload.Repository repository,
			@Nullable ForgejoPayload.Account sender,
			@NotNull EventKind kind,
			@Nullable EventAction action
	) {
		FeedProject project = FeedProject.builder()
				.name(Objects.requireNonNullElse(repository.getFullName(), "?"))
				.url(Objects.requireNonNullElse(repository.getHtmlUrl(), ""))
				.visibility(repository.isHidden() || repository.isInternal() ? Visibility.PRIVATE : Visibility.PUBLIC)
				.homepage(repository.getWebsite() == null || repository.getWebsite().isBlank() ? null : repository.getWebsite())
				.defaultBranch(repository.getDefaultBranch())
				.build();

		return FeedEvent.builder()
				.source(SOURCE)
				.kind(kind)
				.action(action)
				.project(project)
				.sender(sender(sender));
	}

	private static @Nullable FeedSender sender(ForgejoPayload.@Nullable Account account) {
		if (account == null || account.login() == null) return null;

		return FeedSender.builder().name(account.login()).url(account.htmlUrl()).avatar(account.avatarUrl()).build();
	}

	/**
	 * @param payload a webhook's body, with its repository
	 * @param kind    the event's kind
	 * @param action  its action, or null for a kind without any
	 * @return the event's builder, about the webhook's repository and by its sender
	 */
	static @NotNull FeedEvent.FeedEventBuilder base(
			@NotNull ForgejoPayload payload,
			@NotNull EventKind kind,
			@Nullable EventAction action
	) {
		return base(Objects.requireNonNull(payload.getRepository()), payload.getSender(), kind, action);
	}

	private static @Nullable FeedEvent release(ForgejoPayload payload) {
		ForgejoPayload.Release release = payload.getRelease();
		if (release == null || release.isDraft() || payload.getAction() != ForgejoAction.PUBLISHED) return null;

		String name = release.getName();
		boolean named = name != null && !name.isBlank() && !name.equals(release.getTagName());

		return base(payload, EventKind.RELEASE, release.isPrerelease() ? EventAction.PRERELEASED : EventAction.PUBLISHED)
				.reference(release.getTagName())
				.title(named ? name : null)
				.url(release.getHtmlUrl())
				.summary(release.getBody())
				.build();
	}

	private static @Nullable FeedEvent push(ForgejoPayload payload) {
		String ref = payload.getRef();
		if (ref == null || !ref.startsWith(BRANCHES) || payload.getCommits().isEmpty()) return null;

		return base(payload, EventKind.PUSH, EventAction.PUSHED)
				.branch(ref.substring(BRANCHES.length()))
				.url(payload.getCompareUrl())
				.commits(payload.getCommits().stream().map(ForgejoEvents::commit).toList())
				.build();
	}

	private static FeedCommit commit(ForgejoPayload.Commit commit) {
		ForgejoPayload.Author author = commit.getAuthor();
		boolean known = author != null && author.username() != null && !author.username().isBlank();

		return FeedCommit.builder()
				.sha(Objects.requireNonNullElse(commit.getId(), ""))
				.message(Objects.requireNonNullElse(commit.getMessage(), ""))
				.url(Objects.requireNonNullElse(commit.getUrl(), ""))
				.author(known ? author.username() : author == null ? null : author.name())
				.build();
	}

	private static @Nullable FeedEvent fork(ForgejoPayload payload) {
		ForgejoPayload.Repository forked = payload.getForkee();
		ForgejoPayload.Repository fork = Objects.requireNonNull(payload.getRepository());
		if (forked == null) return null;

		return base(forked, payload.getSender(), EventKind.FORK, null).title(fork.getFullName()).url(fork.getHtmlUrl()).build();
	}

	private static @Nullable FeedEvent runFailed(ForgejoPayload payload) {
		ForgejoPayload.Run run = payload.getRun();
		if (run == null || run.getRepository() == null || payload.getAction() != ForgejoAction.FAILURE) return null;

		String repository = Objects.requireNonNullElse(run.getRepository().getHtmlUrl(), "");

		return base(run.getRepository(), run.getTriggerUser(), EventKind.WORKFLOW_FAILED, null)
				.title(run.getTitle())
				.reference("#" + run.getIndexInRepo())
				.url(repository + "/actions/runs/" + run.getIndexInRepo())
				.branch(run.getPrettyref())
				.build();
	}
}
