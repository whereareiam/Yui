package me.whereareiam.yui.common.conversation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.common.conversation.open.ConversationVenue;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Map;

/**
 * Makes the setup of a conversation from {@code conversations.yml} and its options, and the open conversation once its
 * venue is there, new or taken up after a restart.
 */
@Component
@RequiredArgsConstructor
public class ConversationMaker {
	private final @NotNull ObjectProvider<Conversations> config;
	private final @NotNull ConversationUpkeep upkeep;
	private final @NotNull Clock clock;

	@NotNull ConversationSetup setup(@NotNull ConversationOptions options, int people) {
		return ConversationSetup.of(config.getObject(), options, people);
	}

	@NotNull OpenConversation fresh(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup
	) {
		return new OpenConversation(new OpenConversation.Start(purpose, people, clock.instant(), false), venue, setup, upkeep);
	}

	@NotNull OpenConversation kept(
			@NotNull ConversationPersistence.Stored stored,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup
	) {
		OpenConversation.Start start = new OpenConversation.Start(stored.getPurpose(), stored.getPeople(), stored.getOpenedAt(),
				stored.isClosingPaused());

		return new OpenConversation(start, venue, setup, upkeep);
	}
}
