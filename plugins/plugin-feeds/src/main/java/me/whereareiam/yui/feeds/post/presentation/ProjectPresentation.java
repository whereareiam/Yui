package me.whereareiam.yui.feeds.post.presentation;

import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.message.PostMessages;
import me.whereareiam.yui.feeds.post.EventTitles.Title;
import me.whereareiam.yui.feeds.post.PostEmbeds;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Links the project above the event and signs the footer with the sender and any merge branches.
 */
public final class ProjectPresentation extends EventPresentation {
	private static final PostMessages.PullRequest PULL_REQUEST = POSTS.pullRequest();

	public ProjectPresentation(@NotNull TextService texts, @NotNull PostEmbeds embeds) {
		super(texts, embeds);
	}

	@Override
	void heading(EmbedBuilder embed, FeedEvent event, Title title) {
		embed.setAuthor(shorten(event.getProject().getName(), MessageEmbed.AUTHOR_MAX_LENGTH), event.getProject().getUrl());

		String footer = event.getSender();
		if (title == Title.PR_MERGED && event.getBranch() != null && event.getBase() != null) {
			String branches = texts.resolve(PULL_REQUEST.branches(event.getBranch(), event.getBase()));
			footer = footer == null ? branches : footer + " · " + branches;
		}

		if (footer != null) embed.setFooter(shorten(footer, MessageEmbed.TEXT_MAX_LENGTH));
	}

	@Override
	String title(FeedEvent event, Title title) {
		return texts.resolve(title.project(POSTS, event));
	}

	@Override
	@Nullable String conversation(FeedEvent event, Title title) {
		return summary(title == Title.PR_MERGED ? event.getTitle() : event.getSummary());
	}
}
