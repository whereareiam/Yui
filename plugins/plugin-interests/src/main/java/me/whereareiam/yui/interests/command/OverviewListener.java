package me.whereareiam.yui.interests.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.service.GroupPage;
import me.whereareiam.yui.interests.service.ItemPicks;
import me.whereareiam.yui.interests.service.Overview;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The reply of {@code /interests}: a group picked in the overview replaces it with the group's page, picks there are
 * saved at once, and Back shows the overview again with what changed.
 */
@Component
@RequiredArgsConstructor
public class OverviewListener {
	static final String PICK = "pick";
	static final String BACK = "overview";

	private static final Words WORDS = new GeneratedWords();

	private final InteractionService interactions;
	private final FluctlightService fluctlights;
	private final ItemPicks picks;
	private final Overview overview;
	private final GroupPage page;
	private final TextService texts;

	@ComponentListener(Overview.PATH)
	public void onGroup(StringSelectInteractionEvent event) {
		event.deferEdit().queue();

		Fluctlight member = fluctlights.get(event.getUser().getIdLong()).orElse(null);
		if (member == null || event.getValues().isEmpty()) return;

		edit(event, member, event.getValues().getFirst());
	}

	@ComponentListener(PICK)
	public void onPick(StringSelectInteractionEvent event) {
		event.deferEdit().queue();

		Fluctlight member = fluctlights.get(event.getUser().getIdLong()).orElse(null);
		String group = interactions.getAttributes(event).get(GroupPage.GROUP).orElse(null);
		if (member == null || group == null) return;

		// The edit carries the menu again, built from what was saved, or Discord shows the one the message was sent with.
		picks.pick(member.getId(), group, event.getValues()).thenRun(() -> edit(event, member, group));
	}

	@ComponentListener(BACK)
	public void onBack(ButtonInteractionEvent event) {
		event.deferEdit().queue();

		Fluctlight member = fluctlights.get(event.getUser().getIdLong()).orElse(null);
		if (member == null) return;

		picks.shownGroups(member.getId()).thenAccept(shown -> event.getHook()
				.editOriginalEmbeds(overview.embed(member, shown))
				.setComponents(overview.rows(member, shown))
				.queue());
	}

	private void edit(StringSelectInteractionEvent event, Fluctlight member, String group) {
		ComponentAttributes attributes = ComponentAttributes.empty().with(GroupPage.GROUP, group);
		String back = texts.resolve(WORDS.back(), member);

		event.getHook()
				.editOriginalEmbeds(page.embed(member, group))
				.setComponents(List.of(
						ActionRow.of(page.menu(member, group, PICK, attributes)),
						ActionRow.of(interactions.createButton(ButtonStyle.SECONDARY, BACK, back, attributes))
				))
				.queue();
	}
}
