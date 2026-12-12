package me.whereareiam.yui.common.service.lifecycle;

import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The registry of Yui's lifecycle tasks, each by its name: a task registers itself when its bean is made, and the
 * {@link LifecycleOrchestrator} runs them in the order of their dependencies at startup and shutdown. A task without
 * a name is not registered; a later task of the same name replaces the earlier one.
 */
@Component
public class LifecycleTaskRegistry implements Registry<LifecycleTask> {
	private final Map<String, LifecycleTask> tasksByName = new LinkedHashMap<>();

	@Override
	public void register(LifecycleTask task) {
		if (task == null || task.getName() == null || task.getName().isBlank()) return;

		tasksByName.put(task.getName(), task);
	}

	@Override
	public void unregister(LifecycleTask task) {
		tasksByName.remove(task.getName(), task);
	}

	@Override
	public Collection<LifecycleTask> getAll() {
		return tasksByName.values();
	}

	/**
	 * Gives the registered tasks by their names, as they stand now.
	 *
	 * @return a copy of the tasks by name, empty when none is registered
	 */
	public @NotNull Map<String, LifecycleTask> getAllByName() {
		return Map.copyOf(tasksByName);
	}
}
