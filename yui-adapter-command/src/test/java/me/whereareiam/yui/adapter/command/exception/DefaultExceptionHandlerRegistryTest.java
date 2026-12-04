package me.whereareiam.yui.adapter.command.exception;

import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.exception.command.CooldownActiveException;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DefaultExceptionHandlerRegistryTest {
	@Test
	@SuppressWarnings("unchecked")
	void aWrappedException_WithoutAnInteractionToDefer_IsAnsweredByItsRegisteredHandler() {
		JDA6CommandManager<Interaction> manager = mock(JDA6CommandManager.class, RETURNS_DEEP_STUBS);
		IReplyCallback callback = mock(IReplyCallback.class, RETURNS_DEEP_STUBS);
		Fluctlight member = Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();
		Interaction interaction = new Interaction(member, null, null, callback, List.of());

		DefaultExceptionHandlerRegistry registry = new DefaultExceptionHandlerRegistry(
				new ExceptionReplies(manager),
				new KeyTextService(),
				new PlainEmbeds()
		);
		registry.register(CooldownActiveException.class, exception -> ExceptionResponse.message("Wait a moment"));

		registry.replyUnwrapped(new CommandContext<>(interaction, manager), new CooldownActiveException(5));

		verify(callback).reply("Wait a moment");
	}
}
