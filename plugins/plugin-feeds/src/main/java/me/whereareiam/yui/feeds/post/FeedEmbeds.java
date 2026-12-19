package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.message.embed.EmbedDefaults;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Feeds' own embeds, {@code feeds:<kind>} and {@code feeds:<kind>.<action>}, which a route uses for an event it gives
 * no embed of its own: in the look of GitHub's own posts in Discord, headed by who did it, titled by what happened and
 * linking it, with a plain excerpt of what the subject says, and signed with the project and its labels. A push, star,
 * fork or watch names its repository in its title, so it has no footer. The colours are GitHub's; the titles are the
 * texts of {@code messages/<locale>/posts.yml}. {@code feeds:digest} is a digest's.
 */
@Component
public class FeedEmbeds implements EmbedDefaults {
	private static final String EVENT = "feeds:event";
	private static final String TITLE = "{@feeds.posts.";
	private static final String EXCERPT = "{excerpt}";

	@Override
	public @NotNull Map<String, Embed> embeds() {
		Map<String, Embed> embeds = new LinkedHashMap<>();
		embeds.put("event", event());
		embeds.put("digest", digest());

		releases(embeds);
		pushes(embeds);
		pullRequests(embeds);
		issues(embeds);

		comments(embeds);
		repository(embeds);
		discussions(embeds);

		embeds.put("workflow_failed", embed(EVENT, "#F85149", title("workflow-failed"), title("workflow-branch")));
		embeds.put("entry", embed(EVENT, null, title("entry"), EXCERPT));

		return embeds;
	}

	// What every event's embed shares: who did it, the link of what happened, and the project with its labels.
	private static Embed event() {
		Embed event = new Embed();
		Embed.Author author = new Embed.Author();
		author.setName("{sender}");
		author.setUrl("{sender.url}");
		author.setIcon("{sender.avatar}");

		event.setAuthor(author);
		event.setLink("{url}");
		event.setFooter(footer("{project}{labels.count, plural, =0 {} other { · {labels}}}"));

		return event;
	}

	private static void releases(Map<String, Embed> embeds) {
		embeds.put("release", embed(EVENT, "#3FB950", title("release.published"), EXCERPT));
		embeds.put("release.published", embed("feeds:release", null, null, null));
		embeds.put("release.prereleased", embed("feeds:release", null, title("release.prereleased"), null));
	}

	private static void pushes(Map<String, Embed> embeds) {
		embeds.put("push", embed(EVENT, null, null, null));

		Embed pushed = embed("feeds:push", "#7289DA", TITLE + "push.pushed repository=project.name count=commits.count}", "{commits}");
		pushed.setFooter(footer(""));
		embeds.put("push.pushed", pushed);
		embeds.put("push.forced", embed("feeds:push", "#E03C31", title("push.forced"), null));
	}

	private static void pullRequests(Map<String, Embed> embeds) {
		embeds.put("pull_request", embed(EVENT, null, title("pull-request.opened"), EXCERPT));
		embeds.put("pull_request.opened", embed("feeds:pull_request", "#38C172", null, null));
		embeds.put("pull_request.closed", embed("feeds:pull_request", "#000000", title("pull-request.closed"), null));
		embeds.put("pull_request.reopened", embed("feeds:pull_request", null, title("pull-request.reopened"), null));

		embeds.put("pull_request.merged", embed("feeds:pull_request", "#6F42C1", "{base.default, select, true "
				+ "{" + title("pull-request.merged") + "} other {" + title("pull-request.merged-into") + "}}", null));
		embeds.put("pull_request.approved", embed("feeds:pull_request", null, title("pull-request.approved"), null));
		embeds.put("pull_request.changes_requested", embed("feeds:pull_request", null, title("pull-request.changes-requested"), null));
		embeds.put("pull_request.reviewed", embed("feeds:pull_request", null, title("pull-request.reviewed"), null));
	}

	private static void issues(Map<String, Embed> embeds) {
		embeds.put("issue", embed(EVENT, null, title("issue.opened"), EXCERPT));
		embeds.put("issue.opened", embed("feeds:issue", "#EB6420", null, null));
		embeds.put("issue.closed", embed("feeds:issue", "#000000", title("issue.closed"), null));
		embeds.put("issue.reopened", embed("feeds:issue", null, title("issue.reopened"), null));
	}

	private static void comments(Map<String, Embed> embeds) {
		embeds.put("comment", embed(EVENT, "#C0E5A3", title("comment.issue"), EXCERPT));
		embeds.put("comment.issue", embed("feeds:comment", null, null, null));
		embeds.put("comment.pull_request", embed("feeds:comment", null, title("comment.pull-request"), null));
		embeds.put("comment.commit", embed("feeds:comment", null, title("comment.commit"), null));
		embeds.put("comment.discussion", embed("feeds:comment", null, title("comment.discussion"), null));
	}

	// A star, fork or watch is about the repository, which its title names and its star or watch links.
	private static void repository(Map<String, Embed> embeds) {
		Embed star = embed(EVENT, null, title("star"), null);
		star.setLink("{project.url}");
		star.setFooter(footer(""));
		embeds.put("star", star);

		Embed fork = embed(EVENT, null, TITLE + "fork fork=title}", null);
		fork.setFooter(footer(""));
		embeds.put("fork", fork);

		Embed watch = embed("feeds:star", null, title("watch"), null);
		embeds.put("watch", watch);
	}

	private static void discussions(Map<String, Embed> embeds) {
		embeds.put("discussion", embed(EVENT, null, title("discussion.created"), EXCERPT));
		embeds.put("discussion.created", embed("feeds:discussion", null, null, null));
		embeds.put("discussion.answered", embed("feeds:discussion", null, title("discussion.answered"), null));
	}

	// A digest is Yui's count of a project's stars, forks and watches, headed by the project.
	private static Embed digest() {
		Embed digest = new Embed();
		Embed.Author author = new Embed.Author();
		author.setName("{project}");
		author.setUrl("{project.url}");
		digest.setAuthor(author);
		digest.setDescription("{lines}");

		return digest;
	}

	private static Embed embed(String base, @Nullable String color, @Nullable String title, @Nullable String description) {
		Embed embed = Embed.of(base);
		if (color != null) embed.setColor(StyleColor.hex(color));
		embed.setTitle(title);
		embed.setDescription(description);

		return embed;
	}

	private static Embed.Footer footer(String text) {
		Embed.Footer footer = new Embed.Footer();
		footer.setText(text);

		return footer;
	}

	private static String title(String key) {
		return TITLE + key + "}";
	}
}
