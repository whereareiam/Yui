package me.whereareiam.yui.common.permission;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.SettingsReader;
import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.permission.RoleBackedCondition;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The roles that stand for a {@code requires:} list, so Discord can let members in by role: a list of one condition
 * whose type is a {@link RoleBackedCondition} answering roles, each found in Atlas. A list of several conditions asks
 * for all of them, which no one role says; {@link #each} gives the roles of each of them, for Authority to lay over one
 * another. A condition of any other type, or one whose settings do not read now, has no roles.
 */
@Component
@RequiredArgsConstructor
public class RequirementRoles {
	private final @NotNull Conditions conditions;
	private final @NotNull SettingsReader reader;
	private final @NotNull Atlas atlas;

	/**
	 * @param requires a {@code requires:} list, one Conditia has bound already
	 * @return the ids of the roles, holding any of which passes the list; empty when roles cannot stand for it, or a
	 * role it names is unknown
	 */
	public @NotNull Optional<Set<Long>> of(@NotNull Requirements requires) {
		return each(requires).filter(conditions -> conditions.size() == 1).map(List::getFirst);
	}

	/**
	 * The roles of each condition of a list, which all must hold: holding one role of every condition's passes the list.
	 *
	 * @param requires a {@code requires:} list, one Conditia has bound already
	 * @return by condition, in their order, the ids of the roles that stand for it; empty when roles cannot stand for
	 * every condition, or a role one names is unknown
	 */
	public @NotNull Optional<List<Set<Long>>> each(@NotNull Requirements requires) {
		List<Node> lines = requires.getConditions().items();
		if (lines.isEmpty()) return Optional.empty();

		List<Set<Long>> conditions = new ArrayList<>();
		for (Node line : lines) {
			Optional<Set<Long>> roles = condition(line);
			if (roles.isEmpty()) return Optional.empty();

			conditions.add(roles.get());
		}

		return Optional.of(List.copyOf(conditions));
	}

	// The roles of one condition: a line of one condition whose type is role-backed.
	private Optional<Set<Long>> condition(Node line) {
		if (!(line instanceof Node.Mapping mapping) || mapping.entries().size() != 1) return Optional.empty();

		Map.Entry<String, Node> condition = mapping.entries().firstEntry();
		// A value naming its part with "of" is left to Conditia, which alone reads it.
		if (condition.getValue() instanceof Node.Mapping value && value.entries().containsKey("of")) return Optional.empty();

		ConditionType<?> type = conditions.types().get(condition.getKey());
		if (!(type instanceof RoleBackedCondition<?> backed)) return Optional.empty();

		return roles(backed, type, condition.getValue()).flatMap(this::ids);
	}

	// Settings that no longer read, such as a role name Atlas lost on reload, leave the condition to Conditia's check.
	private <S> Optional<List<RoleRef>> roles(RoleBackedCondition<S> backed, ConditionType<?> type, Node value) {
		S settings;
		try {
			settings = reader.read(backed.settings(), value, type.main());
		} catch (IllegalArgumentException unreadable) {
			return Optional.empty();
		}

		return backed.roles(settings);
	}

	// Every role's ids; a role Atlas does not know lets nobody in, so roles cannot stand for the condition.
	private Optional<Set<Long>> ids(List<RoleRef> roles) {
		Set<Long> ids = new HashSet<>();
		for (RoleRef role : roles) {
			Set<Long> found = atlas.ids(role);
			if (found.isEmpty()) return Optional.empty();

			ids.addAll(found);
		}

		return Optional.of(Set.copyOf(ids));
	}
}
