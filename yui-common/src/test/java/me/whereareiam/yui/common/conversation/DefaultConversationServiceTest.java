package me.whereareiam.yui.common.conversation;

import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence.Stored;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.config.template.ConversationsTemplate;
import me.whereareiam.yui.common.conversation.open.ConversationOpener;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Conversations over a restart: a kept one is taken up by the first open of its member and purpose, without opening a
 * second; one whose channel is gone is forgotten and a new one opens; and those nobody takes up are closed.
 */
class DefaultConversationServiceTest {
	private static final long MEMBER = 7L;
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

	private final Opener opener = new Opener();
	private final Kept kept = new Kept();
	private ConversationLedger ledger;
	private DefaultConversationService conversations;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		Conversations settings = new ConversationsTemplate().supply(new Conversations());
		settings.getDefaults().getTranscript().setAudit(false);
		ObjectProvider<Conversations> config = mock(ObjectProvider.class);
		when(config.getObject()).thenReturn(settings);
		ObjectProvider<ConversationPersistence> persistence = mock(ObjectProvider.class);
		when(persistence.getIfAvailable()).thenReturn(kept);

		ledger = new ConversationLedger(persistence, Clock.fixed(NOON, ZoneOffset.UTC));
		ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
		ConversationTranscript transcript = new ConversationTranscript(new RecordingAuditService(), mock(JDA.class), new KeyTextService());
		ConversationClosing closing = new ConversationClosing(ledger, transcript, events, new KeyTextService(), new PlainEmbeds());
		conversations = new DefaultConversationService(config, ledger, closing, events, List.of(opener));
	}

	@Test
	void aKeptConversationIsTakenUpWithoutOpeningASecond() {
		kept.stored.add(new Stored(100L, "onboarding", ConversationType.DIRECT, Set.of(MEMBER), NOON));
		ledger.load();

		Conversation opened = conversations.open("onboarding", List.of(MEMBER), ConversationOptions.none()).join();

		assertSame(opener.adopted, opened);
		assertEquals(0, opener.opened);
	}

	@Test
	void aKeptConversationWhoseChannelIsGoneIsForgottenAndANewOneOpens() {
		kept.stored.add(new Stored(100L, "onboarding", ConversationType.DIRECT, Set.of(MEMBER), NOON));
		opener.gone = true;
		ledger.load();

		conversations.open("onboarding", List.of(MEMBER), ConversationOptions.none()).join();

		assertEquals(1, opener.opened);
		assertEquals(List.of(100L), kept.removed);
	}

	@Test
	void theKeptConversationsNobodyTookUpAreClosed() {
		kept.stored.add(new Stored(100L, "onboarding", ConversationType.DIRECT, Set.of(MEMBER), NOON));
		ledger.load();

		conversations.closeUnclaimed().join();

		assertTrue(opener.closed);
		assertEquals(List.of(100L), kept.removed);
	}

	// Opens and takes up direct conversations without Discord; a kept one is gone when the test says so.
	private static final class Opener implements ConversationOpener {
		private OpenConversation adopted;
		private boolean gone;
		private boolean closed;
		private int opened;

		@Override
		public ConversationType type() {
			return ConversationType.DIRECT;
		}

		@Override
		public CompletableFuture<OpenConversation> open(String purpose, Set<Long> members, ConversationSetup setup) {
			opened++;

			return CompletableFuture.completedFuture(conversation(setup, () -> closed = true));
		}

		@Override
		public CompletableFuture<OpenConversation> adopt(Stored stored, ConversationSetup setup) {
			if (gone) return CompletableFuture.failedFuture(new IllegalStateException("gone"));

			adopted = conversation(setup, () -> closed = true);
			return CompletableFuture.completedFuture(adopted);
		}
	}

	private static OpenConversation conversation(ConversationSetup setup, Runnable onClose) {
		OpenConversation.Kind kind = new OpenConversation.Kind(ConversationType.DIRECT, () -> {
			onClose.run();
			return CompletableFuture.completedFuture(null);
		});
		MessageChannel channel = mock(MessageChannel.class);
		when(channel.getIdLong()).thenReturn(100L);

		return new OpenConversation("onboarding", Set.of(MEMBER), channel, setup, kind);
	}

	// The database, as lists.
	private static final class Kept implements ConversationPersistence {
		private final List<Stored> stored = new ArrayList<>();
		private final List<Long> removed = new ArrayList<>();

		@Override
		public void save(Stored conversation) {
			stored.add(conversation);
		}

		@Override
		public void remove(long channel) {
			removed.add(channel);
		}

		@Override
		public List<Stored> all() {
			return stored;
		}
	}
}
