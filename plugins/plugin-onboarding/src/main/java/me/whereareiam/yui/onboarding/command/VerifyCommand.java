package me.whereareiam.yui.onboarding.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.util.style.StyleKit;
import me.whereareiam.yui.onboarding.api.OnboardingService.Start;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import me.whereareiam.yui.onboarding.message.CommandMessages;
import me.whereareiam.yui.onboarding.message.GeneratedCommandMessages;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * {@code /verify <user>}: a moderator starts onboarding for a member, and reads what happened.
 */
@Component
@RequiredArgsConstructor
public class VerifyCommand {
	private static final CommandMessages.Verify MESSAGES = new GeneratedCommandMessages().verify();
	private static final Map<Start, Supplier<EmbedBuilder>> KINDS = new EnumMap<>(Map.of(
			Start.STARTED, () -> StyleKit.embeds().success(),
			Start.VERIFIED, () -> StyleKit.embeds().info(),
			Start.RUNNING, () -> StyleKit.embeds().info(),
			Start.REFUSED, () -> StyleKit.embeds().error()
	));

	private final OnboardingService onboarding;
	private final TextService texts;

	@Definition("verify")
	@Command("verify <user>")
	public void onCommand(Interaction interaction, @Argument("user") Fluctlight target) {
		Fluctlight moderator = interaction.fluctlight();
		interaction.deferReply(true).queue();

		onboarding.start(target.getId(), moderator.getId())
				.thenAccept(start -> interaction.getHook().editOriginalEmbeds(reply(start, target, moderator)).queue());
	}

	private MessageEmbed reply(Start start, Fluctlight target, Fluctlight moderator) {
		CommandMessages.Reply reply = reply(start);

		return KINDS.get(start).get()
				.setTitle(texts.resolve(reply.title(), moderator))
				.setDescription(texts.resolve(reply.description(target.getAsMention()), moderator))
				.build();
	}

	private static CommandMessages.Reply reply(Start start) {
		return switch (start) {
			case STARTED -> MESSAGES.started();
			case VERIFIED -> MESSAGES.verified();
			case RUNNING -> MESSAGES.running();
			case REFUSED -> MESSAGES.refused();
		};
	}
}
