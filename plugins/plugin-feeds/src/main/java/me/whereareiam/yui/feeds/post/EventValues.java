package me.whereareiam.yui.feeds.post;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSender;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The values an event's embed inserts: the {@link #SHARED shared} ones every source fills, empty where the event has
 * none, and the source's own details under its key ({@code {github.issue.milestone.title}}), which only events of that
 * source have.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EventValues {
	/**
	 * The values every event has.
	 */
	public static final Set<String> SHARED = Set.of(
			"source", "source.name", "kind", "action",
			"sender", "sender.url", "sender.avatar",
			"project", "project.name", "project.url", "project.homepage",
			"title", "reference", "subject", "url", "excerpt", "labels", "labels.count",
			"branch", "base", "base.default", "head", "previous", "changes", "commits", "commits.count"
	);

	/**
	 * The most characters of a subject's own words {@code {excerpt}} has.
	 */
	static final int EXCERPT = 200;

	/**
	 * The most commits {@code {commits}} lists.
	 */
	static final int COMMITS = 5;

	/**
	 * The most characters of a commit's first line {@code {commits}} shows, as GitHub shows them.
	 */
	static final int COMMIT_LINE = 50;

	private static final PostMessages MESSAGES = new GeneratedPostMessages();
	private static final Set<String> ROOTS = SHARED.stream().map(EventValues::root).collect(Collectors.toUnmodifiableSet());

	/**
	 * @param name a value's name, as an embed inserts it
	 * @return whether an event gives it: a shared one, or a source's detail, whose name starts with something else and a
	 * dot
	 */
	public static boolean gives(@NotNull String name) {
		return SHARED.contains(name) || (name.contains(".") && !ROOTS.contains(root(name)));
	}

	/**
	 * @param event an event
	 * @return the values its embed inserts, by name
	 */
	public static @NotNull Map<String, Value> of(@NotNull FeedEvent event) {
		Map<String, Value> values = new LinkedHashMap<>();
		event.getDetails().forEach((path, detail) -> values.put(event.getSource().getKey() + "." + path, Value.text(detail)));

		values.put("source", Value.text(event.getSource().getKey()));
		values.put("source.name", Value.text(event.getSource().getName()));
		values.put("kind", Value.text(event.getKind().getKey()));
		values.put("action", text(event.getAction() == null ? null : event.getAction().getKey()));

		sender(event.getSender(), values);
		project(event.getProject(), values);
		subject(event, values);
		branches(event, values);
		commits(event.getCommits(), values);

		return values;
	}

	/**
	 * @param event an event
	 * @return how the service refers to its subject and its title, {@code #42 Add feeds}, or the project's name without
	 * either
	 */
	static @NotNull String subject(@NotNull FeedEvent event) {
		String subject = Stream.of(event.getReference(), event.getTitle()).filter(Objects::nonNull).collect(Collectors.joining(" "));

		return subject.isEmpty() ? event.getProject().getName() : subject;
	}

	/**
	 * @param sha a commit's id
	 * @return its first seven characters, as a post shows it
	 */
	static @NotNull String sha(@NotNull String sha) {
		return sha.substring(0, Math.min(7, sha.length()));
	}

	/**
	 * @param message a commit's message
	 * @return its first line, cut at {@link #COMMIT_LINE} characters and ended with {@code …} when it is longer
	 */
	static @NotNull String commitLine(@NotNull String message) {
		String line = message.lines().findFirst().orElse("").strip();

		return line.length() <= COMMIT_LINE ? line : line.substring(0, COMMIT_LINE - 1) + "…";
	}

	private static void sender(@Nullable FeedSender sender, Map<String, Value> values) {
		values.put("sender", text(sender == null ? null : sender.getName()));
		values.put("sender.url", text(sender == null ? null : sender.getUrl()));
		values.put("sender.avatar", text(sender == null ? null : sender.getAvatar()));
	}

	private static void project(FeedProject project, Map<String, Value> values) {
		String name = project.getName();
		values.put("project", Value.text(name));
		values.put("project.name", Value.text(name.substring(name.lastIndexOf('/') + 1)));
		values.put("project.url", Value.text(project.getUrl()));
		values.put("project.homepage", text(project.getHomepage()));
	}

	// The subject: how the service refers to it and its title, or the project's name without either, and its words.
	private static void subject(FeedEvent event, Map<String, Value> values) {
		values.put("title", text(event.getTitle()));
		values.put("reference", text(event.getReference()));
		values.put("subject", Value.text(subject(event)));
		values.put("url", text(event.getUrl()));
		values.put("excerpt", text(event.getSummary() == null ? null : PostText.excerpt(event.getSummary(), EXCERPT)));

		values.put("labels", Value.text(String.join(", ", event.getLabels())));
		values.put("labels.count", Value.number(event.getLabels().size()));
		values.put("previous", text(event.getPrevious()));
		values.put("changes", text(event.getChanges()));
	}

	// A merged pull request's base is the default one when the source does not tell it.
	private static void branches(FeedEvent event, Map<String, Value> values) {
		String base = event.getBase();
		values.put("branch", text(event.getBranch()));
		values.put("base", text(base));
		values.put("base.default", Value.flag(base == null || base.equals(event.getProject().getDefaultBranch())));
		values.put("head", text(event.getHead() == null ? null : sha(event.getHead())));
	}

	// The first commits of a push, a line each with its id linking it, and how many more.
	private static void commits(List<FeedCommit> commits, Map<String, Value> values) {
		PostMessages.Push push = MESSAGES.push();
		List<Value> lines = new ArrayList<>();
		commits.stream().limit(COMMITS).forEach(commit -> line(lines, Value.nested(push.commit(sha(commit.getSha()),
				commit.getUrl(), commitLine(commit.getMessage()), Objects.requireNonNullElse(commit.getAuthor(), "?")))));
		if (commits.size() > COMMITS) line(lines, Value.nested(push.more(commits.size() - COMMITS)));

		values.put("commits", Value.joined(lines));
		values.put("commits.count", Value.number(commits.size()));
	}

	private static void line(List<Value> lines, Value line) {
		if (!lines.isEmpty()) lines.add(Value.text("\n"));
		lines.add(line);
	}

	private static Value text(@Nullable String text) {
		return Value.text(text == null ? "" : text);
	}

	private static String root(String name) {
		int dot = name.indexOf('.');

		return dot < 0 ? name : name.substring(0, dot);
	}
}
