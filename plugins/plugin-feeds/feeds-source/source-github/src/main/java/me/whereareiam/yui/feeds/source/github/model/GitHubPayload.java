package me.whereareiam.yui.feeds.source.github.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.feeds.source.github.type.GitHubAction;
import me.whereareiam.yui.feeds.source.github.type.GitHubConclusion;
import me.whereareiam.yui.feeds.source.github.type.GitHubReviewState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What Feeds reads of a GitHub webhook's body. Each event fills the parts it is about, the repository and the sender
 * always; see GitHub's webhook events and payloads.
 */
@Getter
@Builder
@Jacksonized
public final class GitHubPayload {
	@Builder.Default
	private final @NotNull GitHubAction action = GitHubAction.OTHER;
	private final @Nullable Repository repository;
	private final @Nullable Account sender;
	private final @Nullable Subject pullRequest;
	private final @Nullable Subject issue;
	private final @Nullable Subject discussion;
	private final @Nullable Comment comment;
	private final @Nullable Comment answer;
	private final @Nullable Release release;
	@Singular
	private final @NotNull List<Commit> commits;
	private final @Nullable String ref;
	private final @Nullable String compare;
	private final boolean deleted;
	/**
	 * Whether a push rewrote the branch's history.
	 */
	private final boolean forced;
	/**
	 * The commit a pushed branch points to afterwards.
	 */
	private final @Nullable String after;
	private final @Nullable WorkflowRun workflowRun;
	private final @Nullable Review review;
	private final @Nullable Repository forkee;

	/**
	 * A repository, by its owner and name, with its website when it names one.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class Repository {
		private final @Nullable String fullName;
		private final @Nullable String htmlUrl;
		@JsonProperty("private")
		private final boolean hidden;
		private final @Nullable String homepage;
		private final @Nullable String defaultBranch;
	}

	/**
	 * A side of a pull request: the branch it comes from ({@code head}) or merges into ({@code base}).
	 */
	public record Branch(@Nullable String ref) {
	}

	/**
	 * Someone at GitHub, with their profile and picture.
	 */
	public record Account(@Nullable String login, @Nullable String htmlUrl, @Nullable String avatarUrl) {
	}

	/**
	 * A label of an issue, a pull request or a discussion.
	 */
	public record Label(@Nullable String name) {
	}

	/**
	 * A comment, also a discussion's answer; one on a commit names it.
	 */
	public record Comment(@Nullable String htmlUrl, @Nullable String body, @Nullable String commitId) {
	}

	/**
	 * Where something is, such as the pull request an issue is.
	 */
	public record Link(@Nullable String htmlUrl) {
	}

	/**
	 * Who wrote a commit, by name and, where GitHub knows them, login.
	 */
	public record Author(@Nullable String name, @Nullable String username) {
	}

	/**
	 * A submitted review of a pull request.
	 */
	public record Review(@Nullable GitHubReviewState state, @Nullable String htmlUrl, @Nullable String body) {
	}

	/**
	 * A pull request, an issue or a discussion, numbered within its repository. GitHub treats a pull request as an issue
	 * for its comments, and then sets {@code pull_request} on the issue.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class Subject {
		private final long number;
		private final @Nullable String title;
		private final @Nullable String htmlUrl;
		private final @Nullable String body;
		private final boolean merged;
		/**
		 * A pull request's own branch; null for an issue.
		 */
		private final @Nullable Branch head;
		/**
		 * The branch a pull request merges into; null for an issue.
		 */
		private final @Nullable Branch base;
		private final @Nullable Link pullRequest;
		@Singular
		private final @NotNull List<Label> labels;
	}

	/**
	 * A release; a draft is not published yet.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class Release {
		private final @Nullable String name;
		private final @Nullable String tagName;
		private final @Nullable String htmlUrl;
		private final @Nullable String body;
		private final boolean prerelease;
		private final boolean draft;
	}

	/**
	 * One commit of a push.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class Commit {
		private final @Nullable String id;
		private final @Nullable String message;
		private final @Nullable String url;
		private final @Nullable Author author;
	}

	/**
	 * A run of a workflow of GitHub Actions.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class WorkflowRun {
		private final @Nullable String name;
		private final @Nullable String htmlUrl;
		@Builder.Default
		private final @NotNull GitHubConclusion conclusion = GitHubConclusion.OTHER;
		private final @Nullable String headBranch;
	}
}
