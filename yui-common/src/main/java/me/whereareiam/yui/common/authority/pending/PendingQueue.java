package me.whereareiam.yui.common.authority.pending;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The changes that wait for an operator. Nothing of it is stored: each check of the layout and of a channel says again
 * what would wait, so a change that is no longer wanted (a channel back in the file, a plugin started again) stops
 * waiting by itself. A change that starts waiting is announced with a {@link Started}.
 */
@Component
@RequiredArgsConstructor
public class PendingQueue {
	private final Map<Long, Pending.Deletion> deletions = new LinkedHashMap<>();
	private final Map<Long, Pending.RoleDeletion> roleDeletions = new LinkedHashMap<>();
	private final Map<Long, Pending.Take> takes = new LinkedHashMap<>();
	private final Set<Pending> announced = new HashSet<>();
	private final @NotNull ApplicationEventPublisher events;

	/**
	 * Makes the given deletions the ones that wait, as the latest check of the layout found them.
	 */
	public void deletions(@NotNull Collection<Pending.Deletion> waiting) {
		synchronized (this) {
			deletions.clear();
			waiting.forEach(deletion -> deletions.put(deletion.getId(), deletion));
		}
		announce();
	}

	/**
	 * Makes the given role deletions the ones that wait, as the latest check of the roles found them.
	 */
	public void roleDeletions(@NotNull Collection<Pending.RoleDeletion> waiting) {
		synchronized (this) {
			roleDeletions.clear();
			waiting.forEach(deletion -> roleDeletions.put(deletion.getId(), deletion));
		}
		announce();
	}

	/**
	 * Makes the given take the one that waits for its channel, or none when it is {@code null}.
	 */
	public void take(long channel, @Nullable Pending.Take take) {
		synchronized (this) {
			if (take == null) takes.remove(channel);
			else takes.put(channel, take);
		}
		announce();
	}

	/**
	 * Forgets what waits for a channel or role, once it is deleted or let go.
	 */
	public synchronized void forget(long id) {
		deletions.remove(id);
		roleDeletions.remove(id);
		takes.remove(id);
	}

	/**
	 * @return what waits: deletions of channels, then of roles, then takes
	 */
	public synchronized @NotNull List<Pending> waiting() {
		List<Pending> waiting = new ArrayList<>(deletions.values());
		waiting.addAll(roleDeletions.values());
		waiting.addAll(takes.values());

		return List.copyOf(waiting);
	}

	/**
	 * @return whether the change still waits as it was shown
	 */
	public synchronized boolean waits(@NotNull Pending change) {
		return switch (change) {
			case Pending.Deletion deletion -> deletion.equals(deletions.get(deletion.getId()));
			case Pending.RoleDeletion deletion -> deletion.equals(roleDeletions.get(deletion.getId()));
			case Pending.Take take -> take.equals(takes.get(take.getChannel()));
		};
	}

	// Publishes the changes that started waiting since the last announcement; one that waited before is not announced again.
	private void announce() {
		List<Pending> fresh;
		int count;
		synchronized (this) {
			List<Pending> waiting = waiting();
			announced.retainAll(waiting);
			fresh = waiting.stream().filter(change -> !announced.contains(change)).toList();
			announced.addAll(fresh);
			count = waiting.size();
		}
		if (!fresh.isEmpty()) events.publishEvent(new Started(fresh, count));
	}

	/**
	 * Changes started waiting.
	 */
	@Value
	public static class Started {
		/**
		 * The changes that started waiting.
		 */
		@NotNull List<Pending> fresh;

		/**
		 * How many wait now.
		 */
		int waiting;
	}
}
