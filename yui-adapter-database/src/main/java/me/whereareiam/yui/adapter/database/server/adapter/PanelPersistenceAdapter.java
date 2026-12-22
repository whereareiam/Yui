package me.whereareiam.yui.adapter.database.server.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.PanelMessageEntity;
import me.whereareiam.yui.adapter.database.server.repository.PanelMessageRepository;
import me.whereareiam.yui.api.model.PanelMessage;
import me.whereareiam.yui.api.persistence.core.PanelPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Keeps the message each kept panel stands in, in {@code yui_panel_messages}, found by the panel or by the message.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class PanelPersistenceAdapter implements PanelPersistence {
	private final @NotNull PanelMessageRepository messages;

	@Override
	@Transactional(readOnly = true)
	public @NotNull Optional<PanelMessage> message(@NotNull String panel) {
		return messages.findById(panel).map(PanelPersistenceAdapter::model);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull Optional<PanelMessage> byMessage(long message) {
		return messages.findByMessageId(message).map(PanelPersistenceAdapter::model);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull List<PanelMessage> all() {
		return messages.findAll().stream().map(PanelPersistenceAdapter::model).toList();
	}

	@Override
	public void save(@NotNull PanelMessage message) {
		messages.save(new PanelMessageEntity(message.getPanel(), message.getChannel(), message.getMessage(), message.getDigest()));
	}

	@Override
	public void forget(@NotNull String panel) {
		messages.deleteById(panel);
	}

	private static PanelMessage model(PanelMessageEntity row) {
		return new PanelMessage(row.getPanelId(), row.getChannelId(), row.getMessageId(), row.getDigest());
	}
}
