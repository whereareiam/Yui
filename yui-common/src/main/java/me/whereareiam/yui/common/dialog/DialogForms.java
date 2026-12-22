package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.common.dialog.session.DialogSessions;
import me.whereareiam.yui.common.dialog.session.RunningDialog;
import me.whereareiam.yui.common.server.ServerEvents;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A dialog page's form: Fill in opens it as a Discord pop-up with the answers given so far, and sending it hands the
 * texts to the page and draws the dialog again, a hosted one once it saved them. Only the dialog's user may use Fill
 * in, and Discord lets only the one it opened for send a pop-up.
 */
@Component
@RequiredArgsConstructor
public class DialogForms implements InitializingBean {
	private static final String FORM = "dialog.form:";
	private static final String TITLE = "…";

	private final @NotNull ServerEvents events;
	private final @NotNull DialogSessions sessions;
	private final @NotNull DialogView view;
	private final @NotNull DialogAnswers answers;

	@Override
	public void afterPropertiesSet() {
		events.attach(new ListenerAdapter() {
			@Override
			public void onModalInteraction(@NotNull ModalInteractionEvent event) {
				if (event.getModalId().startsWith(FORM)) answered(event);
			}
		});
	}

	@ComponentListener(DialogView.FILL)
	public void onFill(@NotNull ButtonInteractionEvent event) {
		sessions.of(event).ifPresentOrElse(
				running -> fill(event, running),
				() -> event.editMessage(view.ended(event.getUser().getIdLong())).queue()
		);
	}

	private <S> void fill(ButtonInteractionEvent event, RunningDialog<S> running) {
		running.current().ifPresent(page -> event.replyModal(form(running, page)).queue());
	}

	private <S> Modal form(RunningDialog<S> running, DialogPage<S> page) {
		String title = page.show(running.getState(), running.getUser()).getTitle();
		List<Label> inputs = page.fields(running.getState(), running.getUser()).stream()
				.limit(Modal.MAX_COMPONENTS)
				.map(DialogForms::input)
				.toList();

		return Modal.create(FORM + running.getId(), shorten(title == null ? TITLE : title))
				.addComponents(inputs)
				.build();
	}

	private static Label input(DialogField field) {
		TextInput.Builder input = TextInput.create(field.getId(), field.isParagraph() ? TextInputStyle.PARAGRAPH : TextInputStyle.SHORT)
				.setRequired(field.isRequired())
				.setMaxLength(Math.min(field.getMaxLength(), TextInput.MAX_VALUE_LENGTH));
		String value = field.getValue();
		if (value != null && !value.isBlank()) input.setValue(value);

		return Label.of(field.getLabel(), input.build());
	}

	private void answered(ModalInteractionEvent event) {
		String id = event.getModalId().substring(FORM.length());
		sessions.of(id).ifPresentOrElse(
				running -> answer(event, running),
				() -> event.editMessage(view.ended(event.getUser().getIdLong())).queue()
		);
	}

	private <S> void answer(ModalInteractionEvent event, RunningDialog<S> running) {
		Map<String, String> values = event.getValues().stream()
				.collect(Collectors.toMap(ModalMapping::getCustomId, ModalMapping::getAsString));
		running.current().ifPresent(page -> page.answered(running.getState(), values));

		answers.answered(event, running);
	}

	private static String shorten(String title) {
		return title.length() <= Modal.MAX_TITLE_LENGTH ? title : title.substring(0, Modal.MAX_TITLE_LENGTH - 1) + "…";
	}
}
