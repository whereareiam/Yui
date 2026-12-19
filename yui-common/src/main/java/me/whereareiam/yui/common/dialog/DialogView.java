package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.dialog.session.DialogKind;
import me.whereareiam.yui.common.dialog.session.DialogSessions;
import me.whereareiam.yui.common.dialog.session.RunningDialog;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.SelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a dialog as it stands: the page with its menu and the buttons Yui adds (Fill in, Back, Next, Cancel), or the
 * preview with Back, the dialog's own confirm button and Cancel, without Back for a dialog without pages; and what is
 * left of it once it is over. A hosted dialog has no Cancel, since its answers are saved already, and its Next reads
 * Done on the last page.
 */
@Component
@RequiredArgsConstructor
public class DialogView {
	static final String BACK = "dialog.back";
	static final String NEXT = "dialog.next";
	static final String CANCEL = "dialog.cancel";
	static final String CONFIRM = "dialog.confirm";
	static final String CHOOSE = "dialog.choose";
	static final String FILL = "dialog.fill";
	static final String PICK = "dialog.pick";

	private static final Words WORDS = new GeneratedWords();
	private static final DialogMessages MESSAGES = new GeneratedDialogMessages();
	private static final int LABEL = 80;

	private final @NotNull InteractionService interactions;
	private final @NotNull DialogSessions sessions;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	<S> @NotNull MessageCreateData render(@NotNull RunningDialog<S> running) {
		ComponentAttributes attributes = sessions.attributes(running);

		return running.current()
				.map(page -> page(running, page, attributes))
				.orElseGet(() -> preview(running, attributes));
	}

	/**
	 * @param running a dialog whose confirm failed
	 * @param reason  what went wrong
	 * @return its preview again, with the reason above it, so the user can retry or go back
	 */
	<S> @NotNull MessageEditData failed(@NotNull RunningDialog<S> running, @NotNull String reason) {
		Fluctlight user = running.getUser();
		String title = texts.resolve(MESSAGES.failed().title(), user);
		String description = texts.resolve(MESSAGES.failed().description(reason), user);

		return MessageEditData.fromCreateData(new MessageCreateBuilder()
				.applyData(render(running))
				.setContent("**" + title + "**\n" + description)
				.build());
	}

	@NotNull MessageEditData ended(long user) {
		return over(embeds.warning()
				.setTitle(texts.resolve(MESSAGES.ended().title(), user))
				.setDescription(texts.resolve(MESSAGES.ended().description(), user))
				.build());
	}

	@NotNull MessageEditData cancelled(@NotNull Fluctlight user) {
		return over(embeds.info().setTitle(texts.resolve(MESSAGES.cancelled(), user)).build());
	}

	@NotNull MessageEditData done(@NotNull String text) {
		return over(embeds.success().setDescription(text).build());
	}

	private static MessageEditData over(MessageEmbed embed) {
		return new MessageEditBuilder().setContent("").setEmbeds(embed).setComponents(List.of()).build();
	}

	private <S> MessageCreateData page(RunningDialog<S> running, DialogPage<S> page, ComponentAttributes attributes) {
		Fluctlight user = running.getUser();
		List<ActionRow> rows = new ArrayList<>();
		List<SelectOption> choices = page.choices(running.getState(), user);
		if (!choices.isEmpty()) rows.add(ActionRow.of(menu(running, page, choices, attributes)));

		int people = Math.min(page.people(running.getState(), user), SelectMenu.OPTIONS_MAX_AMOUNT);
		if (people > 0)
			rows.add(ActionRow.of(interactions.createEntitySelectMenu(PICK, EntitySelectMenu.SelectTarget.USER, attributes)
					.setRequiredRange(0, people)
					.build()));

		List<Button> buttons = new ArrayList<>();
		if (!page.fields(running.getState(), user).isEmpty())
			buttons.add(interactions.createButton(ButtonStyle.PRIMARY, FILL, texts.resolve(MESSAGES.fill(), user), attributes));

		buttons.add(back(running, attributes));
		buttons.add(next(running, attributes));
		if (running.getKind() instanceof DialogKind.Confirmed<S>) buttons.add(cancel(user, attributes));
		rows.add(ActionRow.of(buttons));

		String step = texts.resolve(MESSAGES.step(running.number(), running.count()), user);

		return new MessageCreateBuilder()
				.setContent(step)
				.setEmbeds(page.show(running.getState(), user))
				.setComponents(rows)
				.build();
	}

	private <S> StringSelectMenu menu(
			RunningDialog<S> running,
			DialogPage<S> page,
			List<SelectOption> choices,
			ComponentAttributes attributes
	) {
		StringSelectMenu.Builder menu = interactions.createStringSelectMenu(CHOOSE, attributes).addOptions(choices);
		int most = Math.min(Math.max(1, page.most(running.getState())), Math.min(choices.size(), StringSelectMenu.OPTIONS_MAX_AMOUNT));
		if (most > 1) menu.setMinValues(0).setMaxValues(most);

		return menu.build();
	}

	// A dialog without pages, a confirmation, asks its question alone: no preview line and nothing to go back to.
	private <S> MessageCreateData preview(RunningDialog<S> running, ComponentAttributes attributes) {
		Fluctlight user = running.getUser();
		if (!(running.getKind() instanceof DialogKind.Confirmed<S> confirmed))
			throw new IllegalStateException("A hosted dialog has no preview: " + running.name());

		String label = shorten(confirmed.getDialog().confirmLabel(running.getState(), user));
		Button confirm = interactions.createButton(ButtonStyle.SUCCESS, CONFIRM, label, attributes);
		MessageCreateBuilder preview = new MessageCreateBuilder().setEmbeds(confirmed.getDialog().preview(running.getState(), user));
		if (running.getPages().isEmpty()) return preview.setComponents(ActionRow.of(confirm, cancel(user, attributes))).build();

		return preview
				.setContent(texts.resolve(MESSAGES.preview(), user))
				.setComponents(ActionRow.of(back(running, attributes), confirm, cancel(user, attributes)))
				.build();
	}

	private Button back(RunningDialog<?> running, ComponentAttributes attributes) {
		String label = texts.resolve(WORDS.back(), running.getUser());

		return interactions.createButton(ButtonStyle.SECONDARY, BACK, label, attributes).withDisabled(running.first());
	}

	// A hosted dialog's last page is the end, so its Next is Done.
	private Button next(RunningDialog<?> running, ComponentAttributes attributes) {
		boolean done = running.getKind() instanceof DialogKind.Hosted<?> && running.last();
		String label = texts.resolve(done ? MESSAGES.done() : WORDS.next(), running.getUser());
		ButtonStyle style = done ? ButtonStyle.SUCCESS : ButtonStyle.PRIMARY;

		return interactions.createButton(style, NEXT, label, attributes).withDisabled(!running.complete());
	}

	private Button cancel(Fluctlight user, ComponentAttributes attributes) {
		return interactions.createButton(ButtonStyle.DANGER, CANCEL, texts.resolve(WORDS.cancel(), user), attributes);
	}

	private static String shorten(String label) {
		return label.length() <= LABEL ? label : label.substring(0, LABEL - 1) + "…";
	}
}
