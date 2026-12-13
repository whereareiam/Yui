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

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The roles that stand for a {@code requires:} list, so Discord can let members in by role: a list of one condition
 * whose type is a {@link RoleBackedCondition} answering roles, each found in Atlas. A list of several conditions asks
 * for all of them, which no role says, as does a condition of any other type or one whose settings do not read now.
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
		List<Node> lines = requires.getConditions().items();
		if (lines.size() != 1 || !(lines.getFirst() instanceof Node.Mapping line) || line.entries().size() != 1) return Optional.empty();

		Map.Entry<String, Node> condition = line.entries().firstEntry();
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
