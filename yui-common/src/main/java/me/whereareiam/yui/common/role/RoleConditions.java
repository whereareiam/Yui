package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.common.fact.FactSources;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * The {@code when} of the declared roles, each bound like any {@code requires:} list, for the member only. A role is
 * given and taken as its conditions change, so each must be a fact, whose source says when it does.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleConditions {
	private final @NotNull Conditions conditions;
	private final @NotNull FactSources facts;
	private final @NotNull RequirementChecks checks;
	private volatile Map<String, DeferredPlace> places = Map.of();

	/**
	 * Takes the declared roles' {@code when}, in place of those before.
	 *
	 * @throws ConditionException when one lists no condition, an unknown one, or one that is no fact; those before stay
	 */
	public synchronized void bind(@NotNull Roles declared) {
		Map<String, DeferredPlace> bound = new LinkedHashMap<>();
		try {
			declared.all().forEach((key, role) -> {
				if (role.getWhen() == null) return;

				DeferredPlace place = conditions.deferredPlace("roles/: " + key + ".when", role.getWhen(), PermissionParts.ACTOR);
				bound.put(key, place);
				check(place);
			});
		} catch (ConditionException exception) {
			bound.values().forEach(DeferredPlace::close);
			throw exception;
		}

		Map<String, DeferredPlace> before = places;
		places = bound;
		before.values().forEach(DeferredPlace::close);
	}

	/**
	 * @param fact a fact
	 * @return the keys of the roles that follow it
	 */
	@NotNull List<String> following(@NotNull String fact) {
		return keys(place -> place.conditions().containsValue(fact));
	}

	/**
	 * @return the keys of the roles that follow any fact
	 */
	@NotNull List<String> all() {
		return keys(place -> true);
	}

	/**
	 * Checks a member against the roles' {@code when}. A role whose conditions cannot be checked now, as when the plugin
	 * of one has stopped, is left out, so the member keeps what they have.
	 *
	 * @param member the member
	 * @param keys   the roles' keys
	 * @return the roles, as the member should hold them
	 */
	@NotNull CompletableFuture<List<HeldRole>> check(@NotNull Member member, @NotNull List<String> keys) {
		Map<String, DeferredPlace> now = places;
		List<CompletableFuture<Optional<HeldRole>>> held = keys.stream()
				.filter(now::containsKey)
				.map(key -> checks.check(now.get(key), member).thenApply(verdict -> held(key, now.get(key), verdict)))
				.toList();

		return CompletableFuture.allOf(held.toArray(CompletableFuture[]::new))
				.thenApply(done -> held.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList());
	}

	private static Optional<HeldRole> held(String key, DeferredPlace place, Verdict verdict) {
		if (verdict instanceof Verdict.Broken broken) {
			log.warn("[Roles] Left the role {} as it is: {} cannot be checked: {}", key, broken.path(), broken.error().getMessage());
			return Optional.empty();
		}

		String reason = place.conditions().values().stream().distinct().collect(Collectors.joining(", "));

		return Optional.of(new HeldRole(RoleRef.of(key), verdict.passed(), reason));
	}

	private List<String> keys(Predicate<DeferredPlace> which) {
		return places.entrySet().stream().filter(role -> which.test(role.getValue())).map(Map.Entry::getKey).toList();
	}

	// Yui learns of a change only from a fact's source; nothing would give or take a role that follows anything else.
	private void check(DeferredPlace place) {
		if (place.conditions().isEmpty()) throw new ConditionException(place.path(), "it lists no condition");

		place.conditions().forEach((path, condition) -> {
			if (facts.find(condition).isPresent()) return;

			String known = facts.all().stream().map(FactSource::fact).collect(Collectors.joining(", "));
			throw new ConditionException(path, "a role follows only what Yui is told about when it changes: " + known);
		});
	}
}
