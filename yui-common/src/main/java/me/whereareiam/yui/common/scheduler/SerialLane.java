package me.whereareiam.yui.common.scheduler;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Executor;

/**
 * Runs what it is given one piece at a time, in the order it was given, on the threads of another executor. What it
 * runs never throws: the scheduler guards it first.
 */
@RequiredArgsConstructor
final class SerialLane implements Executor {
	private final @NotNull Executor threads;
	private final Queue<Runnable> waiting = new ArrayDeque<>();
	private boolean draining;

	@Override
	public void execute(@NotNull Runnable work) {
		synchronized (this) {
			waiting.add(work);
			if (draining) return;

			draining = true;
		}

		threads.execute(this::drain);
	}

	private void drain() {
		while (true) {
			Runnable next;
			synchronized (this) {
				next = waiting.poll();
				if (next == null) {
					draining = false;
					return;
				}
			}

			next.run();
		}
	}
}
