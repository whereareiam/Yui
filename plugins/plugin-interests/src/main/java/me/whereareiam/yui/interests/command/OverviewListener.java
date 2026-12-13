package me.whereareiam.yui.interests.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.dialog.DialogHandle;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.interests.picker.Picker;
import me.whereareiam.yui.interests.service.ItemPicks;
import me.whereareiam.yui.interests.service.Overview;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The reply of {@code /interests}: a group picked in the overview replaces it with the {@link Picker} on that group's
 * page, where each pick is saved at once, and Done shows the overview again with what changed. A member has one such
 * picker open at a time; picking a group again ends the one before.
 */
@Component
@RequiredArgsConstructor
public class OverviewListener {
	private final FluctlightService fluctlights;
	private final ItemPicks picks;
	private final Overview overview;
	private final Picker picker;
	private final Map<Long, DialogHandle> open = new ConcurrentHashMap<>();

	@ComponentListener(Overview.PATH)
	public void onGroup(StringSelectInteractionEvent event) {
		event.deferEdit().queue();

		Fluctlight member = fluctlights.get(event.getUser().getIdLong()).orElse(null);
		if (member == null || event.getValues().isEmpty()) return;

		String group = event.getValues().getFirst();
		InteractionHook reply = event.getHook();
		picks.shownGroups(member.getId()).thenAccept(shown -> {
			if (!shown.contains(group)) {
				reply.editOriginal(overview(member, shown)).queue();
				return;
			}

			DialogHandle before = open.put(member.getId(), picker.open(
					message -> reply.editOriginal(message).submit(),
					member,
					List.of(group),
					shown,
					state -> {
						open.remove(member.getId());
						return picks.shownGroups(member.getId()).thenApply(now -> Optional.of(overview(member, now)));
					}
			));
			if (before != null) before.end();
		});
	}

	private MessageEditData overview(Fluctlight member, List<String> shown) {
		return new MessageEditBuilder()
				.setContent("")
				.setEmbeds(overview.embed(member, shown))
				.setComponents(overview.rows(member, shown))
				.build();
	}
}
