package me.whereareiam.yui.assistant.conversation.stage;

import lombok.AccessLevel;
import lombok.Getter;
import me.whereareiam.yui.assistant.conversation.model.Done;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Mentions;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageHistory;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One Discord channel of a conversation: who writes there, what was written, and what Yui does in it, which is written down
 * instead of sent. Yui is {@link #YUI} in it.
 */
final class Room {
	/**
	 * Yui's name in every conversation.
	 */
	static final String YUI = "Yui";

	private final List<Message> messages = new ArrayList<>();
	private final List<String> said = new ArrayList<>();
	private final List<String> reactions = new ArrayList<>();
	private final Map<String, Member> people = new LinkedHashMap<>();
	private final MessageChannelUnion channel = Mockito.mock(MessageChannelUnion.class);
	@Getter(AccessLevel.PACKAGE)
	private final Guild guild = Mockito.mock(Guild.class);
	@Getter(AccessLevel.PACKAGE)
	private final JDA jda = Mockito.mock(JDA.class);
	private final Clock clock;

	Room(long id, @NotNull Clock clock) {
		this.clock = clock;
		SelfUser self = Mockito.mock(SelfUser.class);
		SelfMember member = Mockito.mock(SelfMember.class);
		identify(self, 1L, YUI);
		Mockito.when(member.getEffectiveName()).thenReturn(YUI);
		Mockito.when(member.getUser()).thenReturn(self);

		Mockito.when(jda.getSelfUser()).thenReturn(self);
		Mockito.when(guild.getSelfMember()).thenReturn(member);
		people.put(YUI, member);

		MessageCreateAction sent = request();
		Mockito.when(channel.getIdLong()).thenReturn(id);
		Mockito.when(channel.getId()).thenReturn(String.valueOf(id));
		Mockito.when(channel.getAsMention()).thenReturn("<#" + id + ">");
		Mockito.when(channel.sendTyping()).thenReturn(rest());
		Mockito.when(channel.sendMessage(ArgumentMatchers.anyString())).thenAnswer(call -> {
			said.add(call.getArgument(0));
			return sent;
		});

		Mockito.when(channel.getHistoryBefore(ArgumentMatchers.anyString(), ArgumentMatchers.anyInt()))
				.thenAnswer(call -> history(call.getArgument(0), call.getArgument(1)));
		Mockito.when(jda.getChannelById(MessageChannel.class, String.valueOf(id))).thenReturn(channel);
	}

	/**
	 * A person's Discord id, by their name; they join the server when first named.
	 *
	 * @param name the name
	 * @return the id
	 */
	long id(@NotNull String name) {
		return person(name).getIdLong();
	}

	/**
	 * Writes a message into the channel.
	 *
	 * @param name  who writes it
	 * @param text  what it says
	 * @param reply whether it is a reply to Yui's last message
	 * @return the message
	 */
	@NotNull Message write(@NotNull String name, @NotNull String text, boolean reply) {
		Message answered = reply ? last() : null;
		Message message = message(5000L + messages.size(), person(name));
		says(message, text);
		Mockito.when(message.getReferencedMessage()).thenReturn(answered);
		hearsYui(message);
		messages.add(message);

		return message;
	}

	/**
	 * What Yui did since it was last asked; what she said stands in the channel from then on.
	 *
	 * @return her messages, and her reactions
	 */
	@NotNull Done done() {
		Done done = new Done(said, reactions);
		said.clear();
		reactions.clear();
		done.getSaid().forEach(text -> write(YUI, text, false));

		return done;
	}

	private Message message(long id, Member member) {
		User author = member.getUser();
		OffsetDateTime at = clock.instant().atOffset(ZoneOffset.UTC);

		Message message = Mockito.mock(Message.class);
		Mockito.when(message.getIdLong()).thenReturn(id);
		Mockito.when(message.getId()).thenReturn(String.valueOf(id));
		Mockito.when(message.getJumpUrl()).thenReturn("https://discord.com/channels/1/" + id);
		Mockito.when(message.getTimeCreated()).thenReturn(at);

		Mockito.when(message.getJDA()).thenReturn(jda);
		Mockito.when(message.getGuild()).thenReturn(guild);
		Mockito.when(message.isFromGuild()).thenReturn(true);
		Mockito.when(message.getChannel()).thenReturn(channel);

		Mockito.when(message.getAuthor()).thenReturn(author);
		Mockito.when(message.getMember()).thenReturn(member);

		return message;
	}

	private void says(Message message, String text) {
		List<User> mentioned = text.contains("@" + YUI) ? List.of(jda.getSelfUser()) : List.of();
		Mentions mentions = Mockito.mock(Mentions.class);
		Mockito.when(mentions.getUsers()).thenReturn(mentioned);

		Mockito.when(message.getMentions()).thenReturn(mentions);
		Mockito.when(message.getContentRaw()).thenReturn(text);
		Mockito.when(message.getContentDisplay()).thenReturn(text);
	}

	// Writes down what Yui answers the message and reacts to it with.
	private void hearsYui(Message message) {
		MessageCreateAction answer = request();
		RestAction<Void> reaction = rest();

		Mockito.when(message.reply(ArgumentMatchers.anyString())).thenAnswer(call -> {
			said.add(call.getArgument(0));
			return answer;
		});
		Mockito.when(message.addReaction(ArgumentMatchers.any())).thenAnswer(call -> {
			reactions.add(call.<Emoji>getArgument(0).getFormatted());
			return reaction;
		});
	}

	private Message last() {
		return messages.reversed().stream().filter(message -> message.getAuthor().getIdLong() == 1L).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("A line replies to Yui, who said nothing before it"));
	}

	private RestAction<MessageHistory> history(String before, int most) {
		List<Message> earlier = messages.stream()
				.filter(message -> message.getIdLong() < Long.parseLong(before))
				.toList()
				.reversed()
				.stream()
				.limit(most)
				.toList();
		MessageHistory history = Mockito.mock(MessageHistory.class);
		Mockito.when(history.getRetrievedHistory()).thenReturn(earlier);
		MessageHistory.MessageRetrieveAction action = Mockito.mock(MessageHistory.MessageRetrieveAction.class);
		Mockito.when(action.complete()).thenReturn(history);

		return action;
	}

	private Member person(String name) {
		Member known = people.get(name);
		if (known != null) return known;

		long id = 100L + people.size();
		User user = Mockito.mock(User.class);
		identify(user, id, name);
		Mockito.when(user.getTimeCreated()).thenReturn(OffsetDateTime.now(clock).minusYears(3));
		Member member = Mockito.mock(Member.class);
		Mockito.when(member.getUser()).thenReturn(user);

		Mockito.when(member.getGuild()).thenReturn(guild);
		Mockito.when(member.getIdLong()).thenReturn(id);
		Mockito.when(member.getId()).thenReturn(String.valueOf(id));
		Mockito.when(member.getEffectiveName()).thenReturn(name);
		Mockito.when(member.getTimeJoined()).thenReturn(OffsetDateTime.now(clock).minusYears(1));

		Mockito.when(guild.getMember(user)).thenReturn(member);
		Mockito.when(guild.getMemberById(id)).thenReturn(member);
		people.put(name, member);

		return member;
	}

	private static void identify(User user, long id, String name) {
		Mockito.when(user.getIdLong()).thenReturn(id);
		Mockito.when(user.getId()).thenReturn(String.valueOf(id));
		Mockito.when(user.getName()).thenReturn(name);
		Mockito.when(user.getEffectiveName()).thenReturn(name);
	}

	private static MessageCreateAction request() {
		return Mockito.mock(MessageCreateAction.class, Mockito.RETURNS_SELF);
	}

	@SuppressWarnings("unchecked")
	private static RestAction<Void> rest() {
		return Mockito.mock(RestAction.class);
	}
}
