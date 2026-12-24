package me.whereareiam.yui.common.server;

import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.GenericEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ServerEventsTest {
	private static final long DIRECT_MESSAGE = 7L;
	private static final long NOTE = 8L;

	private final Server first = server(1);
	private final Server second = server(2);
	private final DirectMessages directMessages = new DirectMessages() {
		@Override
		public void give(long channel, Server server) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean belongs(long channel, Server server) {
			return channel == DIRECT_MESSAGE && server == second;
		}

		@Override
		public void giveNote(long message, Server server) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean belongs(long channel, long message, Server server) {
			return message == NOTE ? server == first : belongs(channel, server);
		}
	};
	private final List<String> heard = new ArrayList<>();
	private final ServerEvents ofFirst = listening(first);
	private final ServerEvents ofSecond = listening(second);

	@Test
	void whatHappensInAServer_IsHeardThereAlone() {
		GuildMemberJoinEvent join = mock(GuildMemberJoinEvent.class);
		Guild guild = mock(Guild.class);
		when(guild.getIdLong()).thenReturn(1L);
		when(join.getGuild()).thenReturn(guild);

		happen(join);

		assertEquals(List.of("1"), heard);
	}

	@Test
	void aDirectMessage_IsHeardByTheServerItBelongsTo() {
		MessageReceivedEvent message = mock(MessageReceivedEvent.class);
		MessageChannelUnion channel = mock(MessageChannelUnion.class);
		when(channel.getIdLong()).thenReturn(DIRECT_MESSAGE);
		when(message.getChannel()).thenReturn(channel);

		happen(message);

		assertEquals(List.of("2"), heard);
	}

	@Test
	void aButtonUnderANote_IsHeardByTheServerThatSentIt() {
		happen(clicked(NOTE));
		happen(clicked(9L));

		assertEquals(List.of("1", "2"), heard);
	}

	@Test
	void whatConcernsNoServer_IsHeardByAll() {
		happen(mock(ReadyEvent.class));

		assertEquals(List.of("1", "2"), heard);
	}

	@Test
	void aListenerThatThrows_LeavesTheOthersTheirEvent() {
		ServerEvents events = new ServerEvents(mock(JDA.class), first, directMessages);
		events.attach(event -> {
			throw new IllegalStateException("broken");
		});
		events.attach(event -> heard.add("after"));

		events.onEvent(mock(ReadyEvent.class));

		assertEquals(List.of("after"), heard);
	}

	private static ButtonInteractionEvent clicked(long message) {
		ButtonInteractionEvent click = mock(ButtonInteractionEvent.class);
		when(click.getChannelIdLong()).thenReturn(DIRECT_MESSAGE);
		when(click.getMessageIdLong()).thenReturn(message);

		return click;
	}

	private void happen(GenericEvent event) {
		ofFirst.onEvent(event);
		ofSecond.onEvent(event);
	}

	private ServerEvents listening(Server server) {
		ServerEvents events = new ServerEvents(mock(JDA.class), server, directMessages);
		events.attach(event -> heard.add(server.getName()));

		return events;
	}

	private static Server server(long id) {
		return Server.builder().id(id).name(String.valueOf(id)).files(ConfigPath.of(Path.of("."))).data(Path.of(".")).build();
	}
}
