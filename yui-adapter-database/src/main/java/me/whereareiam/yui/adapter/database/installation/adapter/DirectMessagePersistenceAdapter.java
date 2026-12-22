package me.whereareiam.yui.adapter.database.installation.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.installation.entity.DirectMessageEntity;
import me.whereareiam.yui.adapter.database.installation.repository.DirectMessageRepository;
import me.whereareiam.yui.installation.api.DirectMessagePersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Keeps in {@code yui_direct_messages} which server each direct message belongs to.
 */
@Component
@RequiredArgsConstructor
public class DirectMessagePersistenceAdapter implements DirectMessagePersistence {
	private final @NotNull DirectMessageRepository repository;

	@Override
	public @NotNull Map<Long, Long> load() {
		return repository.findAll().stream()
				.collect(Collectors.toMap(DirectMessageEntity::getChannelId, DirectMessageEntity::getServerId));
	}

	@Override
	public void save(long channel, long server) {
		repository.save(new DirectMessageEntity(channel, server));
	}
}
