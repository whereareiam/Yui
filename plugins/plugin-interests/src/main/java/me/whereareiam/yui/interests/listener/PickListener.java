package me.whereareiam.yui.interests.listener;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.message.CommandMessages;
import me.whereareiam.yui.interests.message.GeneratedCommandMessages;
import me.whereareiam.yui.interests.service.TopicMenu;
import me.whereareiam.yui.interests.service.TopicPicks;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.springframework.stereotype.Component;

/**
 * A member changed their picks in the topic menu: they are saved at once and the roles follow. In {@code /topics}
 * the reply then says so.
 */
@Component
@RequiredArgsConstructor
public class PickListener {
	private static final CommandMessages MESSAGES = new GeneratedCommandMessages();

	private final InteractionService interactions;
	private final TopicPicks picks;
	private final TextService texts;
	private final Embeds embeds;

	@ComponentListener(TopicMenu.PATH)
	public void onPick(StringSelectInteractionEvent event) {
		event.deferEdit().queue();

		long member = event.getUser().getIdLong();
		picks.pick(member, event.getValues());

		if (!interactions.getAttributes(event).get(TopicMenu.COMMAND).orElse(false)) return;

		event.getHook().editOriginalEmbeds(embeds.success()
				.setTitle(texts.resolve(MESSAGES.topics().saved().title(), member))
				.setDescription(texts.resolve(MESSAGES.topics().saved().description(), member))
				.build()).queue();
	}
}
