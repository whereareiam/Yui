package me.whereareiam.yui.assistant.agent;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.KnowledgeEntry;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fills the agents' sandboxes, one at a time on a lane of the plugin's scheduler: once when one was never filled, as
 * often as its {@code refresh} says, and on {@code /assistant sync}. A failure is logged, and the agent answers with
 * what it had.
 */
@Slf4j
@Component
public class SandboxKeeper {
	private final List<ScheduledJob> refreshes = new CopyOnWriteArrayList<>();
	private final @NotNull Scheduler lane;

	/**
	 * @param scheduler the plugin's scheduler; sandboxes are filled on a lane of it, one at a time, so two fills of
	 *                  one folder never overlap
	 */
	public SandboxKeeper(@NotNull Scheduler scheduler) {
		this.lane = scheduler.serial("knowledge");
	}

	/**
	 * Fills the sandboxes of the agents now running, and schedules their refreshes; those of earlier agents stop.
	 *
	 * @param agents the agents
	 */
	public void keep(@NotNull List<RunningAgent> agents) {
		refreshes.forEach(ScheduledJob::cancel);
		refreshes.clear();
		agents.forEach(this::keep);
	}

	/**
	 * Fills an agent's sandbox anew.
	 *
	 * @param agent the agent
	 * @return when it is filled; failed with the reason when a source could not be read
	 */
	public @NotNull CompletableFuture<Void> refresh(@NotNull RunningAgent agent) {
		FolderSandbox sandbox = agent.getSandbox();
		if (sandbox == null) return CompletableFuture.failedFuture(new IllegalStateException(agent.getName() + " has no knowledge"));

		return lane.submit("fill the knowledge of " + agent.getName(), () -> {
			try {
				sandbox.refresh();
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}

			return null;
		});
	}

	private void keep(RunningAgent agent) {
		FolderSandbox sandbox = agent.getSandbox();
		KnowledgeEntry knowledge = agent.getEntry().getKnowledge();
		if (sandbox == null || knowledge == null) return;

		String name = agent.getName();
		lane.run("fill the knowledge of " + name, () -> fill(name, sandbox, true));
		if (knowledge.getRefresh() == null) return;

		Duration period = Duration.ofSeconds(knowledge.getRefresh().getSeconds());
		refreshes.add(lane.every("refresh the knowledge of " + name, period, () -> fill(name, sandbox, false)));
	}

	private static void fill(String name, FolderSandbox sandbox, boolean once) {
		try {
			if (once)
				sandbox.fillOnce();
			else
				sandbox.refresh();
		} catch (IOException | UncheckedIOException exception) {
			log.warn("[Assistant] The knowledge of {} could not be filled; it answers with what it had", name, exception);
		}
	}
}
