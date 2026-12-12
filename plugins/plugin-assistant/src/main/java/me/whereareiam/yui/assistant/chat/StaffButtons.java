package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.assistant.message.AssistantMessages;
import me.whereareiam.yui.assistant.message.GeneratedAssistantMessages;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The buttons a help agent's answer carries when it offered staff help: one calls the staff role into the thread with
 * the asker's question, the other declines. Only the asker can press them, once.
 */
@Component
@RequiredArgsConstructor
public class StaffButtons {
	static final String CALL = "assistant.staff.call";
	static final String DECLINE = "assistant.staff.decline";

	private static final AssistantMessages MESSAGES = new GeneratedAssistantMessages();
	private static final Key<Long> ASKER = Key.of("assistant.asker", Long.class);
	private static final Key<String> ROLE = Key.of("assistant.role", String.class);
	private static final Key<String> SUMMARY = Key.of("assistant.summary", String.class);

	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;
	private final @NotNull Atlas atlas;

	/**
	 * The buttons for an answer.
	 *
	 * @param asker   the member who asked
	 * @param role    the staff role, an Atlas name or an id
	 * @param summary the question in one sentence, for the staff
	 * @return the row of buttons
	 */
	public @NotNull ActionRow row(@NotNull Message asker, @NotNull RoleRef role, @NotNull String summary) {
		ComponentAttributes attributes = ComponentAttributes.builder()
				.put(ASKER, asker.getAuthor().getIdLong())
				.put(ROLE, String.valueOf(atlas.id(role)))
				.put(SUMMARY, summary)
				.build();
		long reader = asker.getAuthor().getIdLong();

		return ActionRow.of(
				interactions.createButton(ButtonStyle.PRIMARY, CALL, texts.resolve(MESSAGES.callStaff(), reader), attributes),
				interactions.createButton(ButtonStyle.SECONDARY, DECLINE, texts.resolve(MESSAGES.noThanks(), reader), attributes));
	}

	@ComponentListener(CALL)
	public void onCall(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
		ComponentAttributes attributes = interactions.getAttributes(event);
		if (!asker(member, attributes, event)) return;

		String role = attributes.get(ROLE).orElse("");
		String summary = attributes.get(SUMMARY).orElse("");
		event.editComponents(List.of()).queue();
		event.getChannel()
				.sendMessage(texts.resolve(MESSAGES.called("<@&" + role + ">", member.getUser().getAsMention(), summary)))
				.setAllowedMentions(List.of(Message.MentionType.ROLE))
				.mentionRoles(role)
				.queue();
	}

	@ComponentListener(DECLINE)
	public void onDecline(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
		if (asker(member, interactions.getAttributes(event), event)) event.editComponents(List.of()).queue();
	}

	private boolean asker(Fluctlight member, ComponentAttributes attributes, ButtonInteractionEvent event) {
		if (attributes.get(ASKER).filter(asker -> asker == member.getId()).isPresent()) return true;

		event.reply(texts.resolve(MESSAGES.notYours(), member)).setEphemeral(true).queue();

		return false;
	}
}
