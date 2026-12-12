package me.whereareiam.yui.interests.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.interests.service.ItemPicks;
import me.whereareiam.yui.interests.service.Overview;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.springframework.stereotype.Component;

/**
 * {@code /interests}: the member sees what they picked in each group shown to them, and picks a group to change it.
 */
@Component
@RequiredArgsConstructor
public class InterestsCommand {
	private final Overview overview;
	private final ItemPicks picks;

	@Definition("interests")
	@Command("interests")
	public void onCommand(Interaction interaction) {
		Fluctlight member = interaction.getFluctlight();

		IReplyCallback reply = interaction.getReplyCallback();
		reply.deferReply(true).queue();
		picks.shownGroups(member.getId()).thenAccept(shown -> reply.getHook()
				.editOriginalEmbeds(overview.embed(member, shown))
				.setComponents(overview.rows(member, shown))
				.queue());
	}
}
