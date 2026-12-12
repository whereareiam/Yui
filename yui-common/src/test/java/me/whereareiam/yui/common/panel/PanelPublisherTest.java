package me.whereareiam.yui.common.panel;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.PanelMessage;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.persistence.core.InMemoryPanelPersistence;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Leaves a panel alone while its thread is archived or locked: nothing is posted anew and nothing is edited, and the
 * message Yui remembers stays, so its controls still find the panel.
 */
class PanelPublisherTest {
	private static final long THREAD = 3L;

	private final Guild guild = mock(Guild.class);
	private final InMemoryPanelPersistence persistence = new InMemoryPanelPersistence();
	private final PanelPublisher publisher = new PanelPublisher(new FixedHomeGuild(guild), persistence,
			new PanelRenderer(new KeyTextService(), new PlainEmbeds(), new IdleInteractionService()));

	@Test
	void publish_LeavesAPanelInAnArchivedThreadAlone() {
		ThreadChannel thread = thread(true, false);
		persistence.save(new PanelMessage("tickets:ticket-1", THREAD, 9L, "old"));

		publisher.publish(kept());

		verify(thread, never()).retrieveMessageById(anyLong());
		verify(thread, never()).sendMessage(any(MessageCreateData.class));
		assertTrue(persistence.byMessage(9L).isPresent());
	}

	@Test
	void publish_LeavesAPanelInALockedThreadAlone_EvenWithoutAMessage() {
		ThreadChannel thread = thread(false, true);

		publisher.publish(kept());

		verify(thread, never()).sendMessage(any(MessageCreateData.class));
	}

	private ThreadChannel thread(boolean archived, boolean locked) {
		ThreadChannel thread = mock(ThreadChannel.class);
		when(thread.isArchived()).thenReturn(archived);
		when(thread.isLocked()).thenReturn(locked);
		when(guild.getChannelById(GuildMessageChannel.class, THREAD)).thenReturn(thread);

		return thread;
	}

	private static KeptPanel kept() {
		PanelDrawing drawing = () -> List.of(new EmbedBuilder().setDescription("open").build());
		Panel panel = Panel.builder().id("tickets:ticket-1").channel(THREAD).content(drawing).build();

		return new KeptPanel(panel, List.of());
	}
}
