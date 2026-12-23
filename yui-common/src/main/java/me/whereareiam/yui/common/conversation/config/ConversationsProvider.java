package me.whereareiam.yui.common.conversation.config;

import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import me.whereareiam.yui.common.conversation.venue.VenueChannels;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads {@code conversations.yml}. A thread's {@code archive} must be one of Discord's: 1h, 24h, 3d or 1w, and a voice
 * channel's {@code limit} 0 to 99.
 */
@Component
@DependsOn("atlasProvider")
public class ConversationsProvider extends DefaultConfigProvider<Conversations> {
	@Autowired
	private ConversationsTemplate template;

	@Override
	protected Conversations load() {
		Conversations conversations = read("conversations", template.supply(new Conversations()));
		Duration archive = conversations.getTypes().getThread().getArchive();
		try {
			ThreadChannel.AutoArchiveDuration.fromKey((int) (archive.getSeconds() / 60));
		} catch (IllegalArgumentException exception) {
			throw new IllegalStateException("conversations.yml: types.thread.archive is 1h, 24h, 3d or 1w, not " + archive, exception);
		}
		int limit = conversations.getDefaults().getVoice().getLimit();
		if (!VenueChannels.validLimit(limit))
			throw new IllegalStateException("conversations.yml: defaults.voice.limit is 0 to 99, not " + limit);

		return conversations;
	}

	@Override
	public Class<Conversations> getObjectType() {
		return Conversations.class;
	}
}
