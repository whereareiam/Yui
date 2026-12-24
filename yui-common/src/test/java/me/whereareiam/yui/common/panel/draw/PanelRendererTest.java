package me.whereareiam.yui.common.panel.draw;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.action.RecordingActionService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.type.PanelButtonStyle;
import me.whereareiam.yui.api.panel.type.PanelKind;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.common.panel.DefaultPanelService;
import me.whereareiam.yui.common.panel.KeptPanel;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.MessageTopLevelComponentUnion;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponentUnion;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Draws a panel's message: buttons five to a row in their order, each menu on a row of its own, keyed by their places,
 * and no mention in it ever notifies anyone.
 */
class PanelRendererTest {
	private final RecordingActionService actions = new RecordingActionService();
	private final PanelRenderer renderer = new PanelRenderer(new KeyTextService(), new PlainEmbeds(), new IdleInteractionService());

	@Test
	void message_PutsButtonsFiveToARow_AndEachMenuOnARowOfItsOwn() {
		List<ActionControl> controls = new ArrayList<>();
		IntStream.range(0, 6).forEach(index -> controls.add(button()));
		controls.add(menu());
		controls.add(button());
		controls.add(ActionPicker.builder().action("rooms:invite").input("members").target(EntitySelectMenu.SelectTarget.USER).build());

		MessageCreateData message = renderer.message(kept(controls), List.of(embed()));

		List<List<String>> rows = message.getComponents().stream()
				.map(MessageTopLevelComponentUnion::asActionRow)
				.map(row -> row.getComponents().stream().map(PanelRendererTest::id).toList())
				.toList();
		assertEquals(List.of(
				List.of("panel_button#0", "panel_button#1", "panel_button#2", "panel_button#3", "panel_button#4"),
				List.of("panel_button#5"),
				List.of("panel_menu#6"),
				List.of("panel_button#7"),
				List.of("panel_picker#8")
		), rows);
		assertEquals(5, PanelRenderer.rows(controls));
	}

	@Test
	void aButton_IsPrimary_UnlessItHasAStyle_AndTheTranslateButtonStandsAside() {
		List<ActionControl> controls = List.of(
				button(),
				ActionButton.builder().action("rooms:close").style(PanelButtonStyle.DANGER).build(),
				ActionButton.builder().action(DefaultPanelService.TRANSLATE).build()
		);

		MessageCreateData message = renderer.message(kept(controls), List.of(embed()));

		assertEquals(List.of(ButtonStyle.PRIMARY, ButtonStyle.DANGER, ButtonStyle.SECONDARY),
				message.getComponents().getFirst().asActionRow().getButtons().stream().map(Button::getStyle).toList());
	}

	@Test
	void message_MentionsNobody() {
		MessageCreateData message = renderer.message(kept(List.of(button())), List.of(embed()));

		assertTrue(message.getAllowedMentions().isEmpty());
	}

	@Test
	void embeds_AreWhatADrawingDrawsNow() {
		PanelDrawing drawing = () -> List.of(embed());
		Panel panel = Panel.builder().id("rooms:room-1").channel(1L).content(drawing).build();

		assertEquals(List.of(embed()), renderer.embeds(panel));
	}

	@Test
	void digest_ChangesWithThePlacement() {
		MessageCreateData message = renderer.message(kept(List.of(button())), List.of(embed()));

		assertEquals(PanelDigest.of(message, PanelKind.KEPT), PanelDigest.of(message, PanelKind.KEPT));
		assertNotEquals(PanelDigest.of(message, PanelKind.KEPT), PanelDigest.of(message, PanelKind.PINNED));
	}

	private KeptPanel kept(List<ActionControl> controls) {
		Panel panel = Panel.builder().id("guide").channel(1L).content((PanelDrawing) () -> List.of(embed())).controls(controls).build();

		return new KeptPanel(panel, controls.stream().map(control -> actions.bind("guide", control)).toList());
	}

	private static String id(ActionRowChildComponentUnion component) {
		return switch (component.getType()) {
			case BUTTON -> component.asButton().getCustomId();
			case STRING_SELECT -> component.asStringSelectMenu().getCustomId();
			default -> component.asEntitySelectMenu().getCustomId();
		};
	}

	private static ActionButton button() {
		return ActionButton.builder().action("rooms:lock").build();
	}

	private static ActionMenu menu() {
		return ActionMenu.builder().action("rooms:limit").input("limit").option(new ActionMenu.Option("2", Message.of("two"))).build();
	}

	private static MessageEmbed embed() {
		return new EmbedBuilder().setDescription("<@1> keeps the room").build();
	}
}
