package me.whereareiam.yui.interests.picker;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.interests.message.GeneratedJourneyMessages;
import me.whereareiam.yui.interests.message.GroupTexts;
import me.whereareiam.yui.interests.message.JourneyMessages;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.service.GroupNames;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A group's page, the same in onboarding and in {@code /interests}: the group's question in the member's language,
 * with the least they must pick while they picked fewer, and its items as a menu with the member's picks chosen. It
 * applies while the group is shown to the member.
 */
@RequiredArgsConstructor
final class GroupPage implements DialogPage<Picks> {
	private static final int DESCRIPTION = 100;
	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();

	private final @NotNull String id;
	private final @NotNull Group group;
	private final @NotNull GroupNames names;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull Picks picks, @NotNull Fluctlight member) {
		GroupTexts text = new GroupTexts(id);
		String description = texts.has(text.description()) ? texts.resolve(text.description(), member) : "";
		if (!complete(picks))
			description = (description + "\n\n" + texts.resolve(MESSAGES.page().least(String.valueOf(group.getMin())), member)).strip();

		return embeds.primary().setTitle(names.title(member, id)).setDescription(description).build();
	}

	@Override
	public boolean applies(@NotNull Picks picks) {
		return picks.getShown().contains(id);
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull Picks picks, @NotNull Fluctlight member) {
		return group.getItems().keySet().stream().map(item -> option(member, item, picks.getPicked().contains(item))).toList();
	}

	@Override
	public int most(@NotNull Picks picks) {
		return Math.max(1, group.most());
	}

	@Override
	public void chosen(@NotNull Picks picks, @NotNull List<String> values) {
		picks.choose(id, values);
	}

	@Override
	public boolean complete(@NotNull Picks picks) {
		return group.getItems().keySet().stream().filter(picks.getPicked()::contains).count() >= group.getMin();
	}

	private SelectOption option(Fluctlight member, String item, boolean picked) {
		SelectOption option = SelectOption.of(names.name(member, id, item), item).withDefault(picked);
		Message description = new GroupTexts(id).description(item);
		if (!texts.has(description)) return option;

		String line = texts.resolve(description, member);
		if (line.isBlank()) return option;

		return option.withDescription(line.length() > DESCRIPTION ? line.substring(0, DESCRIPTION) : line);
	}
}
