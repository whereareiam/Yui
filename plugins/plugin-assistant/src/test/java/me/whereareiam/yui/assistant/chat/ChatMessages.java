package me.whereareiam.yui.assistant.chat;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.feature.trigger.model.Heard;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Mentions;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Discord messages and agents' triggers for the tests of the chat: messages of members in a server whose bot, Yui, has
 * the id {@link #YUI}, and triggers that hold by what the message is.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ChatMessages {
	/**
	 * Yui's own id.
	 */
	public static final long YUI = 1L;

	/**
	 * A text channel.
	 *
	 * @param id its id
	 * @return the channel
	 */
	public static @NotNull MessageChannelUnion text(@NotNull String id) {
		MessageChannelUnion channel = mock(MessageChannelUnion.class);
		when(channel.getId()).thenReturn(id);
		when(channel.getIdLong()).thenReturn(Long.parseLong(id));

		return channel;
	}

	/**
	 * A member's message, which Yui may reply to.
	 *
	 * @param id          its id
	 * @param channel     its channel
	 * @param author      the member's id
	 * @param text        what it says
	 * @param mentionsYui whether it mentions Yui
	 * @return the message
	 */
	public static @NotNull Message message(long id, @NotNull MessageChannelUnion channel, long author, @NotNull String text,
			boolean mentionsYui) {
		SelfUser self = mock(SelfUser.class);
		when(self.getIdLong()).thenReturn(YUI);
		JDA jda = mock(JDA.class);
		when(jda.getSelfUser()).thenReturn(self);
		Mentions mentions = mock(Mentions.class);
		when(mentions.getUsers()).thenReturn(mentionsYui ? List.<User>of(self) : List.of());

		User user = user(author);
		Guild guild = guild();
		MessageCreateAction reply = reply();

		Message message = mock(Message.class);
		when(message.getIdLong()).thenReturn(id);
		when(message.getId()).thenReturn(String.valueOf(id));
		when(message.getJDA()).thenReturn(jda);
		when(message.getAuthor()).thenReturn(user);
		when(message.getMentions()).thenReturn(mentions);
		when(message.getContentRaw()).thenReturn(text);
		when(message.getContentDisplay()).thenReturn(text);
		when(message.getChannel()).thenReturn(channel);
		when(message.getGuild()).thenReturn(guild);
		when(message.reply(anyString())).thenReturn(reply);

		return message;
	}

	/**
	 * Triggers that hold when a test says so of what the agent heard.
	 *
	 * @param holds when they hold
	 * @return the triggers
	 */
	public static @NotNull DeferredPlace triggers(@NotNull Predicate<Heard> holds) {
		DeferredPlace place = mock(DeferredPlace.class);
		when(place.check(any())).thenAnswer(call -> CompletableFuture.completedFuture(
				holds.test(call.<Situation>getArgument(0).get(TriggerParts.HEARD))
						? new Verdict.Passed()
						: new Verdict.Failed("triggers", "test", List.of(), Optional.empty(), Map.of())));

		return place;
	}

	private static User user(long id) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		when(user.getId()).thenReturn(String.valueOf(id));
		when(user.getEffectiveName()).thenReturn("member-" + id);

		return user;
	}

	private static Guild guild() {
		SelfMember self = mock(SelfMember.class);
		when(self.getEffectiveName()).thenReturn("Yui");
		Guild guild = mock(Guild.class);
		when(guild.getSelfMember()).thenReturn(self);

		return guild;
	}

	private static MessageCreateAction reply() {
		MessageCreateAction reply = mock(MessageCreateAction.class);
		when(reply.mentionRepliedUser(anyBoolean())).thenReturn(reply);
		when(reply.setAllowedMentions(anyCollection())).thenReturn(reply);

		return reply;
	}
}
