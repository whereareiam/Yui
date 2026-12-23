package me.whereareiam.yui.common.conversation;

import lombok.Getter;
import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.deadline.InMemoryDeadlines;
import me.whereareiam.yui.api.deadline.prompt.InMemoryPrompts;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.common.conversation.closing.ConversationClosing;
import me.whereareiam.yui.common.conversation.closing.ConversationTranscript;
import me.whereareiam.yui.common.conversation.closing.ConversationWarning;
import me.whereareiam.yui.common.conversation.closing.DefaultClosingTexts;
import me.whereareiam.yui.common.conversation.config.ConversationsTemplate;
import me.whereareiam.yui.common.conversation.open.ConversationOpener;
import me.whereareiam.yui.common.conversation.open.ConversationOpeners;
import me.whereareiam.yui.common.conversation.venue.ConversationAccess;
import me.whereareiam.yui.common.limit.DefaultLimits;
import net.dv8tion.jda.api.JDA;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.context.PayloadApplicationEvent;
import org.springframework.context.support.StaticApplicationContext;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;

/**
 * Yui's conversations put together without Discord or a database: {@code conversations.yml}'s defaults, the database
 * as lists, the prompts and deadlines of their closing in memory, Authority recording what it is asked to keep, the events
 * published, and the openers a test gives.
 */
@Getter
final class ConversationTestbed {
	private final Conversations settings = new ConversationsTemplate().supply(new Conversations());
	private final Kept kept = new Kept();
	private final InMemoryPrompts prompts = new InMemoryPrompts();
	private final InMemoryDeadlines deadlines = new InMemoryDeadlines();
	private final RecordingChannelAccess channelAccess = new RecordingChannelAccess();
	private final List<Object> published = new ArrayList<>();
	private final ConversationLedger ledger;
	private final ConversationMaker maker;
	private final ConversationClosing closing;
	private final DefaultConversationService conversations;
	private final ConversationActivity activity;

	ConversationTestbed(Clock clock, ConversationOpener... openers) {
		settings.getDefaults().getTranscript().setAudit(false);
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("conversations", settings);
		beans.addBean("persistence", kept);

		ledger = new ConversationLedger(beans.getBeanProvider(ConversationPersistence.class),
				new DefaultLimits(beans.getBeanProvider(LimitPersistence.class), clock));
		StaticApplicationContext events = new StaticApplicationContext();
		events.addApplicationListener((PayloadApplicationEvent<?> event) -> published.add(event.getPayload()));
		events.refresh();
		ConversationTranscript transcript = new ConversationTranscript(new RecordingAuditService(), mock(JDA.class), new KeyTextService(),
				clock);
		ConversationWarning warning = new ConversationWarning(new DefaultClosingTexts(new KeyTextService()));
		closing = new ConversationClosing(ledger, transcript, warning, prompts, deadlines, events, clock);
		ConversationAccess access = new ConversationAccess(channelAccess);
		ConversationUpkeep upkeep = new ConversationUpkeep(ledger, closing, access);
		maker = new ConversationMaker(beans.getBeanProvider(Conversations.class), upkeep, clock);
		conversations = new DefaultConversationService(new ConversationOpeners(List.of(openers)), maker, ledger, closing, access, events);
		activity = new ConversationActivity(ledger, closing, upkeep, events);
	}

	/**
	 * The database, as lists.
	 */
	@Getter
	static final class Kept implements ConversationPersistence {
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

		Stored last() {
			return stored.getLast();
		}
	}
}
