package me.whereareiam.yui.common.panel.draw;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.component.ButtonGrid;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.PanelTexts;
import me.whereareiam.yui.api.panel.type.PanelButtonStyle;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.panel.DefaultPanelService;
import me.whereareiam.yui.common.panel.KeptPanel;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponent;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Draws a panel: its fixed texts in their style, in the server's language for its message or in a member's for the
 * translate button's reply, or the embeds its owner draws; then its controls, buttons side by side and each menu on a
 * row of its own. Its messages mention nobody, whatever its embeds hold. A text the installation has not written is left out.
 */
@Component
@RequiredArgsConstructor
public class PanelRenderer {
	/**
	 * The path of a panel's buttons. A button's key is its place among the panel's controls, so it works on a panel
	 * posted before a restart; the panel is found by its message. In a reply, the reply's key and {@value #VIEW} come
	 * before the place.
	 */
	public static final String BUTTON = "panel_button";

	/**
	 * The path of a panel's menus of options, keyed like its buttons.
	 */
	public static final String MENU = "panel_menu";

	/**
	 * The path of a panel's menus of members, roles or channels, keyed like its buttons.
	 */
	public static final String PICKER = "panel_picker";

	/**
	 * What stands between a reply's key and a control's place in the key of a control of a panel shown in a reply.
	 */
	public static final String VIEW = ".";

	/**
	 * The start of the id of a form an action of a panel's control opens; the control's key follows.
	 */
	private static final String FORM = Constants.PREFIX + ":panel_form#";

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	/**
	 * @param controls a panel's controls, in their order
	 * @return how many rows of a message they take
	 */
	public static int rows(@NotNull List<? extends ActionControl> controls) {
		int rows = 0;
		int buttons = 0;
		for (ActionControl control : controls) {
			if (!(control instanceof ActionButton)) {
				rows += Math.ceilDiv(buttons, ButtonGrid.ROW) + 1;
				buttons = 0;
				continue;
			}
			buttons++;
		}

		return rows + Math.ceilDiv(buttons, ButtonGrid.ROW);
	}

	/**
	 * @param panel a panel
	 * @return what it shows now, in the server's language: none for fixed texts without a written title or description
	 */
	public @NotNull List<MessageEmbed> embeds(@NotNull Panel panel) {
		return switch (panel.getContent()) {
			case PanelTexts fixed -> written(fixed) ? List.of(styled(fixed, null)) : List.of();
			case PanelDrawing drawing -> List.copyOf(drawing.draw());
		};
	}

	/**
	 * @param panel  a panel
	 * @param reader a member
	 * @return what it shows now, its texts in the member's language
	 */
	public @NotNull List<MessageEmbed> embeds(@NotNull Panel panel, @NotNull Fluctlight reader) {
		return switch (panel.getContent()) {
			case PanelTexts fixed -> written(fixed) ? List.of(embed(fixed, reader)) : List.of();
			case PanelDrawing drawing -> List.copyOf(drawing.draw());
		};
	}

	/**
	 * @param kept  a panel with its controls
	 * @param shown what it shows, as {@link #embeds} drew it
	 * @return its message, in the server's language, its controls keyed by their places; it mentions nobody
	 */
	public @NotNull MessageCreateData message(@NotNull KeptPanel kept, @NotNull List<MessageEmbed> shown) {
		return draw(kept, shown, "", texts::resolve);
	}

	/**
	 * @param kept   a panel shown in a reply only one member sees, with its controls
	 * @param shown  what it shows
	 * @param view   the reply's key among the replies shown now
	 * @param reader the member
	 * @return its message, in the member's language, its controls keyed by the reply and their places
	 */
	public @NotNull MessageCreateData view(
			@NotNull KeptPanel kept,
			@NotNull List<MessageEmbed> shown,
			@NotNull String view,
			@NotNull Fluctlight reader
	) {
		return draw(kept, shown, view + VIEW, message -> texts.resolve(message, reader));
	}

	/**
	 * @param key a used control's key
	 * @return the id of the form its action may open, whose values come back to the control
	 */
	public static @NotNull String form(@NotNull String key) {
		return FORM + key;
	}

	/**
	 * @param formId the id of a sent form
	 * @return the key of the control whose action opened it, empty for another form
	 */
	public static @NotNull Optional<String> formKey(@NotNull String formId) {
		return formId.startsWith(FORM) ? Optional.of(formId.substring(FORM.length())) : Optional.empty();
	}

	private MessageCreateData draw(KeptPanel kept, List<MessageEmbed> shown, String prefix, Function<Message, String> resolve) {
		List<ActionRow> rows = new ArrayList<>();
		List<Button> buttons = new ArrayList<>();
		List<ActionBinding> controls = kept.getControls();
		for (int index = 0; index < controls.size(); index++) {
			ActionBinding binding = controls.get(index);
			ActionRowChildComponent component = component(binding, prefix + index, resolve);
			if (component instanceof Button button) {
				buttons.add(button);
				continue;
			}

			rows.addAll(ButtonGrid.rows(buttons));
			buttons.clear();
			rows.add(ActionRow.of(component));
		}
		rows.addAll(ButtonGrid.rows(buttons));

		return new MessageCreateBuilder().setEmbeds(shown).setComponents(rows).setAllowedMentions(List.of()).build();
	}

	private ActionRowChildComponent component(ActionBinding binding, String key, Function<Message, String> resolve) {
		String label = resolve.apply(binding.label());

		return switch (binding.getControl()) {
			case ActionButton button -> button(button, key, label);
			case ActionMenu menu -> menu(menu, key, label, resolve);
			case ActionPicker picker -> picker(picker, key, label);
		};
	}

	/**
	 * @param fixed  a panel's texts
	 * @param reader a member
	 * @return the texts in the member's language
	 */
	public @NotNull MessageEmbed embed(@NotNull PanelTexts fixed, @NotNull Fluctlight reader) {
		return styled(fixed, reader.getPrimaryLanguage());
	}

	private boolean written(PanelTexts fixed) {
		return has(fixed.getTitle()) || has(fixed.getDescription());
	}

	private MessageEmbed styled(PanelTexts fixed, @Nullable DiscordLocale language) {
		Function<Message, String> resolve = message -> language == null ? texts.resolve(message) : texts.resolve(message, language);
		EmbedBuilder own = new EmbedBuilder();
		Optional.ofNullable(fixed.getTitle()).filter(this::has).map(resolve).ifPresent(own::setTitle);
		Optional.ofNullable(fixed.getDescription()).filter(this::has).map(resolve).ifPresent(own::setDescription);
		Optional.ofNullable(fixed.getImage()).filter(this::has).map(resolve).ifPresent(own::setImage);

		return embeds.of(ChosenEmbed.builder().embed(fixed.getStyle()).own(own.build()).language(language).build()).build();
	}

	private boolean has(Message message) {
		return message != null && texts.has(message);
	}

	// Without a style of its own, the translate button stands aside from the panel's other controls.
	private Button button(ActionButton button, String key, String label) {
		boolean translates = DefaultPanelService.TRANSLATE.equals(button.getAction());
		PanelButtonStyle usual = translates ? PanelButtonStyle.SECONDARY : PanelButtonStyle.PRIMARY;
		PanelButtonStyle style = button.getStyle() == null ? usual : button.getStyle();

		return interactions.createKeyedButton(style.getDiscord(), BUTTON, key, label);
	}

	private StringSelectMenu menu(ActionMenu menu, String key, String label, Function<Message, String> resolve) {
		return interactions.createKeyedStringSelectMenu(MENU, key)
				.setPlaceholder(label)
				.setRequiredRange(menu.getMin(), menu.getMax())
				.addOptions(menu.getOptions().stream()
						.map(option -> SelectOption.of(resolve.apply(option.getLabel()), option.getValue()))
						.toList())
				.build();
	}

	private EntitySelectMenu picker(ActionPicker picker, String key, String label) {
		return interactions.createKeyedEntitySelectMenu(PICKER, key, picker.getTargets())
				.setPlaceholder(label)
				.setRequiredRange(picker.getMin(), picker.getMax())
				.build();
	}
}
