package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.model.component.ComponentAttributes;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.message.GeneratedJourneyMessages;
import me.whereareiam.yui.interests.message.GeneratedTopicMessages;
import me.whereareiam.yui.interests.message.JourneyMessages;
import me.whereareiam.yui.interests.message.TopicMessages;
import me.whereareiam.yui.interests.model.Topics;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * The menu members pick topics in, the same in onboarding and in {@code /topics}: every topic of {@code topics.yml}
 * with its name and description in the member's language, their picks already chosen, any number or none.
 */
@Component
@RequiredArgsConstructor
public class TopicMenu {
	/**
	 * The menu's path.
	 */
	public static final String PATH = "pick";

	/**
	 * Set on the menu of {@code /topics}, whose reply then says that the picks are saved.
	 */
	public static final Key<Boolean> COMMAND = Key.of("interests.command", Boolean.class);

	private static final int DESCRIPTION = 100;
	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();
	private static final TopicMessages TOPICS = new GeneratedTopicMessages();

	private final InteractionService interactions;
	private final ObjectProvider<Topics> topics;
	private final TextService texts;

	public StringSelectMenu menu(Fluctlight member, Set<String> picked, ComponentAttributes attributes) {
		List<SelectOption> options = topics.getObject().all().keySet().stream()
				.map(topic -> option(topic, member, picked.contains(topic)))
				.toList();

		return interactions.createStringSelectMenu(PATH, attributes)
				.setPlaceholder(texts.resolve(MESSAGES.topics().placeholder(), member))
				.setMinValues(0)
				.setMaxValues(Math.max(1, options.size()))
				.addOptions(options)
				.build();
	}

	private SelectOption option(String id, Fluctlight member, boolean picked) {
		TopicMessages.Topic topic = TOPICS.topic(id);
		String name = texts.has(topic.name()) ? texts.resolve(topic.name(), member) : id;
		SelectOption option = SelectOption.of(name, id).withDefault(picked);
		if (!texts.has(topic.description())) return option;

		String description = texts.resolve(topic.description(), member);
		if (description.isBlank()) return option;

		return option.withDescription(description.length() > DESCRIPTION ? description.substring(0, DESCRIPTION) : description);
	}
}
