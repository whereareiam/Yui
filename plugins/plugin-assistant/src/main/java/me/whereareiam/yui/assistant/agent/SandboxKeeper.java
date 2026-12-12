package me.whereareiam.yui.assistant.agent;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.yui.assistant.model.config.agent.knowledge.KnowledgeEntry;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Fills the agents' sandboxes on a thread of its own: once when one was never filled, as often as its
 * {@code refresh} says, and on {@code /assistant sync}. A failure is logged, and the agent answers with what it had.
 */
@Slf4j
@Component
public class SandboxKeeper {
	private final List<ScheduledFuture<?>> refreshes = new CopyOnWriteArrayList<>();
	private final ScheduledExecutorService sandboxes = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "yui-assistant-sandboxes");
		thread.setDaemon(true);

		return thread;
	});

	/**
	 * Fills the sandboxes of the agents now running, and schedules their refreshes; those of earlier agents stop.
	 *
	 * @param agents the agents
	 */
	public void keep(@NotNull List<RunningAgent> agents) {
		refreshes.forEach(refresh -> refresh.cancel(false));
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

		return CompletableFuture.runAsync(() -> {
			try {
				sandbox.refresh();
			} catch (IOException exception) {
				throw new UncheckedIOException(exception);
			}
		}, sandboxes);
	}

	@PreDestroy
	void stop() {
		sandboxes.shutdownNow();
	}

	private void keep(RunningAgent agent) {
		FolderSandbox sandbox = agent.getSandbox();
		KnowledgeEntry knowledge = agent.getEntry().getKnowledge();
		if (sandbox == null || knowledge == null) return;

		sandboxes.execute(() -> fill(agent.getName(), sandbox, true));
		if (knowledge.getRefresh() == null) return;

		long seconds = knowledge.getRefresh().getSeconds();
		refreshes.add(sandboxes.scheduleWithFixedDelay(() -> fill(agent.getName(), sandbox, false), seconds, seconds, TimeUnit.SECONDS));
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
