package me.whereareiam.yui.api.authority;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Writes the {@code requires:} lists of access entries that code makes, as a file would.
 *
 * <pre>{@code
 * new AccessEntry(AccessLevel.VOICE, AccessRequirements.of("role", List.of(room.getRole())), null, null);
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AccessRequirements {
	/**
	 * A list of one condition with a list of values, as {@code - user: [1, 2]} reads.
	 *
	 * @param condition the condition's name
	 * @param values    its values, written in their order
	 * @return the list
	 */
	public static @NotNull Requirements of(@NotNull String condition, @NotNull Collection<?> values) {
		Node list = new Node.Sequence(values.stream().<Node>map(value -> new Node.Scalar(String.valueOf(value))).toList());

		return Requirements.of(new Node.Sequence(List.of(Node.Mapping.of(condition, list))));
	}

	/**
	 * A list that asks for all of two lists; what both ask for is asked once.
	 *
	 * @param first  a list, empty for everyone
	 * @param second another
	 * @return the list of both
	 */
	public static @NotNull Requirements both(@NotNull Requirements first, @NotNull Requirements second) {
		List<Node> conditions = new ArrayList<>(first.getConditions().items());
		second.getConditions().items().stream().filter(condition -> !conditions.contains(condition)).forEach(conditions::add);

		return conditions.isEmpty() ? Requirements.none() : Requirements.of(new Node.Sequence(List.copyOf(conditions)));
	}
}
