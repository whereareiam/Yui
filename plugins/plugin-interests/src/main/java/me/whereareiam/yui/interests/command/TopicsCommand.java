package me.whereareiam.yui.interests.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.interests.message.CommandMessages;
import me.whereareiam.yui.interests.message.GeneratedCommandMessages;
import me.whereareiam.yui.interests.service.TopicMenu;
import me.whereareiam.yui.interests.service.TopicPicks;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import org.springframework.stereotype.Component;

/**
 * {@code /topics}: the member picks their topics again, in the menu onboarding showed them.
 */
@Component
@RequiredArgsConstructor
public class TopicsCommand {
	private static final CommandMessages MESSAGES = new GeneratedCommandMessages();

	private final TopicPicks picks;
	private final TopicMenu menu;
	private final TextService texts;
	private final Embeds embeds;

	@Definition("topics")
	@Command("topics")
	public void onCommand(Interaction interaction) {
		Fluctlight member = interaction.getFluctlight();
		ComponentAttributes attributes = ComponentAttributes.builder().put(TopicMenu.COMMAND, true).build();

		interaction.getReplyCallback()
				.replyEmbeds(embeds.primary()
						.setTitle(texts.resolve(MESSAGES.topics().menu().title(), member))
						.setDescription(texts.resolve(MESSAGES.topics().menu().description(), member))
						.build())
				.addComponents(ActionRow.of(menu.menu(member, picks.of(member.getId()), attributes)))
				.setEphemeral(true)
				.queue();
	}
}
