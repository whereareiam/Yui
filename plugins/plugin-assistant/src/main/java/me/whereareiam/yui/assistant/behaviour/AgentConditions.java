package me.whereareiam.yui.assistant.behaviour;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Binds an agent's conditions, its {@code triggers}, what it {@code considers} and the {@code when} of its situational
 * pieces, each about the member who wrote, where they wrote and what the agent heard.
 */
@Component
@RequiredArgsConstructor
public class AgentConditions {
	/**
	 * What addresses an agent whose entry names no triggers.
	 */
	static final String DEFAULT_TRIGGERS = "- any: [assistant:mention:, assistant:reply:]";

	private final @NotNull Conditions conditions;
	private final @NotNull ConfigReader reader;

	/**
	 * @param name  the agent's name
	 * @param entry its entry
	 * @return its triggers, bound
	 * @throws IllegalArgumentException when they name a condition that does not exist
	 */
	public @NotNull DeferredPlace triggers(@NotNull String name, @NotNull AgentEntry entry) {
		Requirements requires = entry.getTriggers() == null ? reader.parse(DEFAULT_TRIGGERS, Requirements.class) : entry.getTriggers();

		return bind("agents." + name + ".triggers", requires);
	}

	/**
	 * @param name  the agent's name
	 * @param entry its entry
	 * @return what makes it consider a message, bound, or {@code null} when its entry names nothing
	 * @throws IllegalArgumentException when it names a condition that does not exist
	 */
	public @Nullable DeferredPlace considers(@NotNull String name, @NotNull AgentEntry entry) {
		return entry.getConsiders() == null ? null : bind("agents." + name + ".considers", entry.getConsiders());
	}

	/**
	 * @param name  the agent's name
	 * @param entry its entry
	 * @return its situational pieces, their conditions bound
	 * @throws IllegalArgumentException when one names a condition that does not exist
	 */
	public @NotNull List<Piece> pieces(@NotNull String name, @NotNull AgentEntry entry) {
		List<Piece> pieces = new ArrayList<>();
		for (int index = 0; index < entry.getBehaviour().size(); index++) {
			String path = "agents." + name + ".behaviour[" + index + "].when";
			pieces.add(new Piece(bind(path, entry.getBehaviour().get(index).getWhen()), entry.getBehaviour().get(index).getSay()));
		}

		return pieces;
	}

	private DeferredPlace bind(String path, Requirements requires) {
		return conditions.deferredPlace(path, requires, PermissionParts.ACTOR, PermissionParts.LOCATION, TriggerParts.HEARD);
	}
}
