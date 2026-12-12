package me.whereareiam.yui.adapter.command.permission;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.permission.PermissionParts;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The place of each command's {@code requires:}, bound once and kept until its definition reloads. A command is bound
 * as the context it belongs to registers it, so a condition that names an unknown type, audience or part stops Yui's
 * start for one of Yui's commands, and the plugin's start for one of a plugin's, with its path
 * ({@code commands.clear.requires[0].audience}).
 */
@Component
@DependsOn("atlasProvider")
@RequiredArgsConstructor
public class CommandPlaces implements Reloadable {
	private final @NotNull Conditions conditions;
	private final @NotNull CommandDefinitionRegistry definitions;
	private final @NotNull Registry<Reloadable> reloadables;
	private final Map<String, Bound> places = new ConcurrentHashMap<>();

	@PostConstruct
	void start() {
		reloadables.register(this);
	}

	/**
	 * @param id         the command's id, such as {@code clear}
	 * @param definition its definition
	 * @return the place its requirements are checked at
	 */
	public @NotNull DeferredPlace place(@NotNull String id, @NotNull CommandDefinition definition) {
		Bound bound = places.compute(id, (ignored, existing) -> {
			if (existing != null && existing.definition() == definition) return existing;
			if (existing != null) existing.place().close();

			DeferredPlace place = conditions.deferredPlace("commands." + id + ".requires", definition.getRequires(),
					PermissionParts.ACTOR, PermissionParts.INTERACTION);
			return new Bound(definition, place);
		});

		return bound.place();
	}

	@Override
	public void reload() {
		places.values().forEach(bound -> bound.place().close());
		places.clear();
		definitions.getAll().forEach(this::place);
	}

	private record Bound(CommandDefinition definition, DeferredPlace place) {
	}
}
