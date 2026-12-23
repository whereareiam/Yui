package me.whereareiam.yui.common.permission;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.SettingsReader;
import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.permission.AnyOfCondition;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.common.permission.member.RoleCondition;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The roles that stand for a {@code requires:} list, so Discord can let members in by role: a list of one condition,
 * {@code role:} of one role, or an {@link AnyOfCondition} whose every value roles of {@code roles/} are given for,
 * each found in Atlas. A list of several conditions asks for all of them, which no one role says; {@link #each} gives
 * the roles of each of them, for Authority to lay over one another. A condition of any other type, or one whose
 * settings do not read now, has no roles.
 */
@Component
@RequiredArgsConstructor
public class RequirementRoles {
	private final @NotNull Conditions conditions;
	private final @NotNull SettingsReader reader;
	private final @NotNull Atlas atlas;
	private final @NotNull ObjectProvider<Roles> declared;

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

	// The roles of one condition: role: of one role is that role; a condition of values, the roles given for them.
	private Optional<Set<Long>> condition(Node line) {
		Map.Entry<String, Node> condition = single(line).orElse(null);
		if (condition == null) return Optional.empty();

		ConditionType<?> type = conditions.types().get(condition.getKey());
		Optional<List<RoleRef>> roles = type instanceof RoleCondition role
				? read(role.settings(), type, condition.getValue()).map(RoleCondition.Settings::getRoles).filter(named -> named.size() == 1)
				: values(type, condition.getValue()).flatMap(asked -> given(condition.getKey(), type, asked));

		return roles.flatMap(this::ids);
	}

	// The declared roles given for some of the values, the widest first, when together they are given for every one.
	private Optional<List<RoleRef>> given(String condition, ConditionType<?> type, Set<?> asked) {
		Map<RoleRef, Set<?>> given = new LinkedHashMap<>();
		declared.getObject().all().forEach((key, role) -> only(role.getWhen())
				.filter(when -> when.getKey().equals(condition))
				.flatMap(when -> values(type, when.getValue()))
				.filter(asked::containsAll)
				.ifPresent(values -> given.put(RoleRef.of(key), values)));

		Set<Object> covered = new HashSet<>();
		List<RoleRef> roles = given.entrySet().stream()
				.sorted(Comparator.comparingInt(role -> -role.getValue().size()))
				.filter(role -> covered.addAll(role.getValue()))
				.map(Map.Entry::getKey)
				.toList();

		return covered.isEmpty() || !covered.containsAll(asked) ? Optional.empty() : Optional.of(roles);
	}

	// The condition of a list that has one.
	private static Optional<Map.Entry<String, Node>> only(@Nullable Requirements requires) {
		if (requires == null || requires.getConditions().items().size() != 1) return Optional.empty();

		return single(requires.getConditions().items().getFirst());
	}

	// The condition of a line, by its name; a value naming its part with "of" is left to Conditia, which alone reads it.
	private static Optional<Map.Entry<String, Node>> single(Node line) {
		if (!(line instanceof Node.Mapping mapping) || mapping.entries().size() != 1) return Optional.empty();

		Map.Entry<String, Node> condition = mapping.entries().firstEntry();
		boolean namesItsPart = condition.getValue() instanceof Node.Mapping value && value.entries().containsKey("of");

		return namesItsPart ? Optional.empty() : Optional.of(condition);
	}

	private Optional<Set<?>> values(@Nullable ConditionType<?> type, Node value) {
		return type instanceof AnyOfCondition<?> values ? values(values, type, value) : Optional.empty();
	}

	private <S> Optional<Set<?>> values(AnyOfCondition<S> values, ConditionType<?> type, Node value) {
		return read(values.settings(), type, value).map(values::values);
	}

	// Settings that no longer read, such as a role name Atlas lost on reload, leave the condition to Conditia's check.
	private <S> Optional<S> read(Class<S> settings, ConditionType<?> type, Node value) {
		try {
			return Optional.of(reader.read(settings, value, type.main()));
		} catch (IllegalArgumentException unreadable) {
			return Optional.empty();
		}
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
