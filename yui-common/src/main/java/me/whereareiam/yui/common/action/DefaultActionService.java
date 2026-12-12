package me.whereareiam.yui.common.action;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionService;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.common.service.lifecycle.StartupFinishedEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Yui's {@link ActionService}. A button bound while Yui starts waits until every plugin started, since the action it
 * names may be a plugin's that starts after the one showing the button; then every waiting button is checked, and
 * those that do not hold stop Yui's start, each named by its place. A button bound afterwards is checked at once.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultActionService implements ActionService {
	private final @NotNull ActionRegistry registry;
	private final @NotNull ActionInputs inputs;
	private final @NotNull ActionRunner runner;
	private final @NotNull Conditions conditions;

	private final List<CheckedBinding> waiting = new ArrayList<>();
	private boolean started;

	@Override
	public @NotNull ActionBinding bind(@NotNull String place, @NotNull ActionButton button) {
		CheckedBinding binding = new CheckedBinding(place, button, runner);
		synchronized (waiting) {
			if (!started) {
				waiting.add(binding);
				return binding;
			}
		}

		check(binding);

		return binding;
	}

	/**
	 * Checks the buttons bound while Yui started, once every plugin has.
	 *
	 * @throws IllegalStateException naming every button that does not hold
	 */
	@EventListener(StartupFinishedEvent.class)
	public void startupFinished() {
		List<CheckedBinding> bound;
		synchronized (waiting) {
			started = true;
			bound = List.copyOf(waiting);
			waiting.clear();
		}

		List<String> problems = new ArrayList<>();
		for (CheckedBinding binding : bound) {
			try {
				check(binding);
			} catch (IllegalArgumentException problem) {
				problems.add(problem.getMessage());
			}
		}

		if (problems.isEmpty()) return;

		problems.forEach(problem -> log.error("[Actions] {}", problem));
		throw new IllegalStateException("Buttons that do not hold stop Yui: " + String.join("; ", problems));
	}

	// The action is offered, the input fits its type and the requirements bind.
	private void check(CheckedBinding binding) {
		ActionButton button = binding.getButton();
		try {
			String place = binding.getPlace();
			ActionRegistry.Offered<?> action = registry.find(button.getAction())
					.orElseThrow(() -> new IllegalArgumentException(place + ".action: there is no action " + button.getAction()));
			inputs.read(place, action, button.getWith());

			DeferredPlace requires = conditions.deferredPlace(binding.getPlace() + ".requires", button.getRequires(),
					PermissionParts.ACTOR, PermissionParts.INTERACTION);
			binding.checked(requires);
		} catch (ConditionException problem) {
			IllegalArgumentException named = new IllegalArgumentException(problem.getMessage(), problem);
			binding.failed(named);
			throw named;
		} catch (IllegalArgumentException problem) {
			binding.failed(problem);
			throw problem;
		}
	}
}
