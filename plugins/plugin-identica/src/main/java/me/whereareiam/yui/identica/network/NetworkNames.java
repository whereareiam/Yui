package me.whereareiam.yui.identica.network;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.identica.entity.NetworkNameEntity;
import me.whereareiam.yui.identica.repository.NetworkNameRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What members read for a network: the name it calls itself when it connects, kept for while it is offline and over a
 * restart. The id it has in {@code settings.yml} stands in for one that never connected.
 */
@Component
@RequiredArgsConstructor
public class NetworkNames {
	private final @NotNull NetworkNameRepository repository;
	private final @NotNull Map<String, String> names = new ConcurrentHashMap<>();

	/**
	 * @param network the network's id
	 * @return its name
	 */
	public @NotNull String of(@NotNull String network) {
		String known = names.get(network);
		if (known != null) return known;

		String kept = repository.findById(network).map(NetworkNameEntity::getName).orElse(network);
		String learned = names.putIfAbsent(network, kept);

		return learned == null ? kept : learned;
	}

	/**
	 * @param network the network's id
	 * @param name    what it calls itself
	 * @return whether it is not known by this name yet
	 */
	public boolean isNew(@NotNull String network, @NotNull String name) {
		return !name.equals(names.get(network));
	}

	/**
	 * Keeps a network's name.
	 *
	 * @param network the network's id
	 * @param name    what it calls itself
	 */
	public void keep(@NotNull String network, @NotNull String name) {
		repository.save(new NetworkNameEntity(network, name));
		names.put(network, name);
	}
}
