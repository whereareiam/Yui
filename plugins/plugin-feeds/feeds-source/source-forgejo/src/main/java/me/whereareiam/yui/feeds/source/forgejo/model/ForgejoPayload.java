package me.whereareiam.yui.feeds.source.forgejo.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.feeds.source.forgejo.type.ForgejoAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What Feeds reads of a Forgejo webhook's body. Each event fills the parts it is about; see Forgejo's
 * {@code modules/structs/hook.go}. A fork names the forked repository {@code forkee} and the new fork
 * {@code repository}, and an Actions run carries its repository in {@code run}.
 */
@Getter
@Builder
@Jacksonized
public final class ForgejoPayload {
	@Builder.Default
	private final @NotNull ForgejoAction action = ForgejoAction.OTHER;
	private final @Nullable Repository repository;
	private final @Nullable Account sender;
	private final @Nullable Subject pullRequest;
	private final @Nullable Subject issue;
	private final @Nullable Comment comment;
	private final @Nullable Release release;
	@Singular
	private final @NotNull List<Commit> commits;
	private final @Nullable String ref;
	private final @Nullable String compareUrl;
	private final @Nullable Repository forkee;
	private final @Nullable Review review;
	private final @Nullable Run run;
	private final boolean isPull;

	/**
	 * A side of a pull request: the branch it comes from ({@code head}) or merges into ({@code base}).
	 */
	public record Branch(@Nullable String ref) {
	}

	/**
	 * Someone at the instance, with their profile and picture.
	 */
	public record Account(@Nullable String login, @Nullable String htmlUrl, @Nullable String avatarUrl) {
	}

	/**
	 * A label of an issue or a pull request.
	 */
	public record Label(@Nullable String name) {
	}

	/**
	 * A comment on an issue or a pull request.
	 */
	public record Comment(@Nullable String htmlUrl, @Nullable String body) {
	}

	/**
	 * Who wrote a commit, by name and, where Forgejo knows them, user name.
	 */
	public record Author(@Nullable String name, @Nullable String username) {
	}

	/**
	 * What a review said.
	 */
	public record Review(@Nullable String content) {
	}

	/**
	 * A repository, by its owner and name, with its website when it names one; an {@code internal} one is seen only by
	 * the instance's members.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class Repository {
		private final @Nullable String fullName;
		private final @Nullable String htmlUrl;
		@JsonProperty("private")
		private final boolean hidden;
		private final boolean internal;
		private final @Nullable String website;
		private final @Nullable String defaultBranch;
	}

	/**
	 * A pull request or an issue, numbered within its repository.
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
	 * A run of Forgejo Actions, numbered within its repository.
	 */
	@Getter
	@Builder
	@Jacksonized
	public static final class Run {
		private final @Nullable String title;
		private final @Nullable Repository repository;
		private final long indexInRepo;
		private final @Nullable String prettyref;
		private final @Nullable Account triggerUser;
	}
}
