package me.whereareiam.yui.common.conversation.venue;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.common.conversation.held.KeptConversation;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Keeps the channel of a channel or voice conversation through Authority: an entry for its people, one for each staff
 * role, each at the level of its kind, then the entries of the code that opened it. Its path, {@code
 * yui:conversations.<purpose>.<channel>}, is Yui's own, so neither a reload of {@code channels/} nor a stopping plugin
 * lets the channel go; a deleted channel is let go by Authority itself.
 */
@Component
@RequiredArgsConstructor
public class ConversationAccess {
	private final @NotNull ChannelAccess access;

	/**
	 * Keeps the channel with the entries the conversation comes to now.
	 *
	 * @param conversation the conversation
	 * @param change       why: {@link AccessChange#CHOSEN} for what the conversation's code changes,
	 *                     {@link AccessChange#CHECKED} for one taken up after a restart
	 * @throws me.whereareiam.conditia.exception.ConditionException when an entry names an unknown condition
	 */
	public void keep(@NotNull KeptConversation conversation, @NotNull AccessChange change) {
		keep(conversation, conversation.getAccess(), change);
	}

	/**
	 * Keeps the channel with the opening code's entries given, as when it replaces them.
	 *
	 * @param conversation the conversation
	 * @param own          the opening code's entries
	 * @param change       why
	 * @throws me.whereareiam.conditia.exception.ConditionException when an entry names an unknown condition
	 */
	public void keep(@NotNull KeptConversation conversation, @NotNull List<AccessEntry> own, @NotNull AccessChange change) {
		AccessLevel level = conversation.level();
		long channel = conversation.getChannel().getIdLong();
		List<AccessEntry> entries = entries(conversation.getPeople().keySet(), conversation.getSetup().getStaff(), own, level);
		access.keep(channel, "yui:conversations." + conversation.getPurpose() + "." + channel, entries, change);
	}

	/**
	 * @param people the people's user ids
	 * @param staff  the staff roles
	 * @param own    the opening code's own entries
	 * @param level  what the people and staff may do
	 * @return the entries: the people, each staff role, then the code's own
	 */
	static @NotNull List<AccessEntry> entries(
			@NotNull Collection<Long> people,
			@NotNull List<RoleRef> staff,
			@NotNull List<AccessEntry> own,
			@NotNull AccessLevel level
	) {
		List<AccessEntry> entries = new ArrayList<>();
		if (!people.isEmpty())
			entries.add(new AccessEntry(level, requires("user", people.stream().sorted().map(String::valueOf).toList()), null, null));
		staff.forEach(role -> entries.add(new AccessEntry(level, requires("role", List.of(role.getText())), null, null)));
		entries.addAll(own);

		return List.copyOf(entries);
	}

	// A requires: list of one condition with a list of values, as "- user: [1, 2]" reads.
	private static Requirements requires(String condition, List<String> values) {
		Node list = new Node.Sequence(values.stream().<Node>map(Node.Scalar::new).toList());

		return Requirements.of(new Node.Sequence(List.of(Node.Mapping.of(condition, list))));
	}
}
