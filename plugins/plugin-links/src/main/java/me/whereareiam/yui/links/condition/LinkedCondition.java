package me.whereareiam.yui.links.condition;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.conditia.result.Reason;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.AnyOfCondition;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.links.member.LinkedMembers;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@code links:linked: identica:lantern}: the actor has an account linked with one of the listed targets. Until a target's
 * plugin told who is linked, the condition is broken, which lets nobody pass, not under {@code not} either, and leaves the
 * roles that follow it as they are.
 */
@Component
@RequiredArgsConstructor
public final class LinkedCondition implements ConditionType.Single<Actor, LinkedCondition.Settings>,
		AnyOfCondition<LinkedCondition.Settings> {
	private final @NotNull LinkedMembers members;

	/**
	 * The targets, any of which holds.
	 */
	@Getter
	public static final class Settings {
		private final @NotNull List<LinkTarget> targets;

		@JsonCreator
		public Settings(@JsonProperty("targets") @NotNull List<LinkTarget> targets) {
			this.targets = List.copyOf(targets);
		}
	}

	/**
	 * The actor has no account linked with any of the targets.
	 */
	public static final class NotLinked implements Reason {
	}

	@Override
	public @NotNull String name() {
		return "linked";
	}

	@Override
	public @NotNull Class<Actor> subject() {
		return Actor.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Set<Class<? extends Reason>> reasons() {
		return Set.of(NotLinked.class);
	}

	@Override
	public @NotNull Outcome holds(@NotNull Actor subject, @NotNull Settings settings) {
		long member = subject.getUser().getIdLong();
		List<Optional<Boolean>> linked = settings.getTargets().stream().map(target -> members.find(target, member)).toList();
		if (linked.contains(Optional.of(true))) return Outcome.pass();
		if (linked.contains(Optional.<Boolean>empty()))
			throw new IllegalStateException("It is not known yet who is linked with " + settings.getTargets());

		return Outcome.fail(new NotLinked());
	}

	@Override
	public @NotNull Set<LinkTarget> values(@NotNull Settings settings) {
		return Set.copyOf(settings.getTargets());
	}
}
