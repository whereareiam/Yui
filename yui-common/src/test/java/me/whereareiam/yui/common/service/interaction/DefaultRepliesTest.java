package me.whereareiam.yui.common.service.interaction;

import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.message.Words;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageCreateAction;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A reply is the text in an embed only its user sees, a follow-up once the interaction was answered.
 */
class DefaultRepliesTest {
	private static final Words WORDS = new GeneratedWords();

	private final DefaultReplies replies = new DefaultReplies(new KeyTextService(), new PlainEmbeds());

	@Test
	void aReply_IsTheTextOnlyItsUserSees() {
		IReplyCallback interaction = interaction(false);
		ReplyCallbackAction action = mock(ReplyCallbackAction.class, RETURNS_SELF);
		ArgumentCaptor<MessageEmbed> embed = ArgumentCaptor.forClass(MessageEmbed.class);
		when(interaction.replyEmbeds(embed.capture())).thenReturn(action);

		replies.warning(interaction, WORDS.cancel());

		assertEquals("words.cancel", embed.getValue().getDescription());
		verify(action).setEphemeral(true);
		verify(action).queue();
	}

	@Test
	void anAnsweredInteraction_GetsAFollowUp() {
		IReplyCallback interaction = interaction(true);
		InteractionHook hook = mock(InteractionHook.class);
		WebhookMessageCreateAction<?> action = mock(WebhookMessageCreateAction.class, RETURNS_SELF);
		when(interaction.getHook()).thenReturn(hook);
		when(hook.sendMessageEmbeds(any(MessageEmbed.class))).thenAnswer(call -> action);

		replies.success(interaction, WORDS.confirm());

		verify(action).setEphemeral(true);
		verify(action).queue();
		verify(interaction, never()).replyEmbeds(any(MessageEmbed.class));
	}

	private static IReplyCallback interaction(boolean acknowledged) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(42L);
		IReplyCallback interaction = mock(IReplyCallback.class);
		when(interaction.getUser()).thenReturn(user);
		when(interaction.isAcknowledged()).thenReturn(acknowledged);

		return interaction;
	}
}
