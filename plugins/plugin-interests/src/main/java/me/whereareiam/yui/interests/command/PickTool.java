package me.whereareiam.yui.interests.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolParameter;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.service.GroupNames;
import me.whereareiam.yui.interests.service.ItemPicks;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Assistant's tool {@code interests:pick}: changes the picks of the member who wrote the message, in one group shown to
 * them, as their own pick in {@code /interests} would; the group's {@code min} and {@code max} hold, and the roles
 * follow through the fact. Nobody else's picks are reached: the member is the message's author, never the model's.
 */
@Component
@WithPlugin("assistant")
@RequiredArgsConstructor
public class PickTool implements AssistantTool {
	private final @NotNull ObjectProvider<Groups> groups;
	private final @NotNull ItemPicks picks;
	private final @NotNull GroupNames names;
	private final @NotNull FluctlightService fluctlights;

	@Override
	public @NotNull String name() {
		return "pick";
	}

	@Override
	public @NotNull String description() {
		return "Changes the interests the member you are answering picked in one group, as /interests does, and with them "
				+ "their roles. Only for them, never for anyone else. First tell them exactly what you will add and remove, "
				+ "and call it only after they said yes.";
	}

	@Override
	public @NotNull List<ToolParameter> parameters() {
		return List.of(
				ToolParameter.text("group", "The group's id"),
				ToolParameter.texts("add", "The ids of the items to pick, an empty list for none"),
				ToolParameter.texts("remove", "The ids of the items to unpick, an empty list for none"));
	}

	@Override
	public @NotNull String run(@NotNull ToolCall call) {
		Member member = call.getContext().getMember();
		List<String> shown = picks.shownGroups(member.getIdLong()).join();
		String id = call.getArguments().text("group");
		Group group = groups.getObject().group(id).filter(found -> shown.contains(id))
				.orElseThrow(() -> new ToolMistakeException("The member has no group " + id + "; theirs are " + offered(shown) + "."));

		Set<String> add = known(id, group, call.getArguments().texts("add"));
		Set<String> remove = known(id, group, call.getArguments().texts("remove"));
		if (add.stream().anyMatch(remove::contains)) throw new ToolMistakeException("An item cannot be both added and removed.");

		Set<String> before = picked(member.getIdLong(), group);
		List<String> after = group.getItems().keySet().stream()
				.filter(item -> add.contains(item) || before.contains(item) && !remove.contains(item))
				.toList();
		Fluctlight reader = fluctlights.get(member.getUser());
		if (after.size() < group.getMin())
			return "Nothing changed: " + names.title(reader, id) + " needs at least " + group.getMin() + " picked, and this leaves "
					+ after.size() + ".";
		if (after.size() > group.most())
			return "Nothing changed: " + names.title(reader, id) + " allows at most " + group.most() + " picked, and this makes "
					+ after.size() + ".";
		if (Set.copyOf(after).equals(before)) return "Nothing changed: the member's picks were already so.";

		picks.pick(member.getIdLong(), id, after).join();

		return changed(reader, id, before, after);
	}

	private String changed(Fluctlight reader, String group, Set<String> before, List<String> after) {
		List<String> added = after.stream().filter(item -> !before.contains(item)).toList();
		List<String> removed = before.stream().filter(item -> !after.contains(item)).toList();

		return "Changed " + names.title(reader, group) + ": added " + items(reader, group, added) + "; removed "
				+ items(reader, group, removed) + ". Picked now: " + items(reader, group, after) + ". Their roles follow.";
	}

	private Set<String> known(String id, Group group, List<String> items) {
		Set<String> unknown = new HashSet<>(items);
		unknown.removeAll(group.getItems().keySet());
		if (!unknown.isEmpty())
			throw new ToolMistakeException("The group " + id + " has no item " + String.join(", ", unknown) + "; its items are "
					+ String.join(", ", group.getItems().keySet()) + ".");

		return Set.copyOf(items);
	}

	private Set<String> picked(long member, Group group) {
		return picks.picked(member).stream().filter(group.getItems()::containsKey).collect(Collectors.toSet());
	}

	private String offered(List<String> shown) {
		return shown.isEmpty() ? "none" : shown.stream()
				.map(id -> id + " (" + String.join(", ", groups.getObject().all().get(id).getItems().keySet()) + ")")
				.collect(Collectors.joining(", "));
	}

	private String items(Fluctlight reader, String group, List<String> items) {
		if (items.isEmpty()) return "nothing";

		return items.stream().map(item -> names.name(reader, group, item) + " (" + item + ")").collect(Collectors.joining(", "));
	}
}
