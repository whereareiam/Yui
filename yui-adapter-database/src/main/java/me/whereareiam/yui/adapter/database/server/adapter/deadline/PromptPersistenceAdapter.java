package me.whereareiam.yui.adapter.database.server.adapter.deadline;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.deadline.PromptEntity;
import me.whereareiam.yui.adapter.database.server.repository.deadline.PromptRepository;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Keeps the prompts that are asked in {@code yui_prompts}, their question's answers in {@code yui_prompt_answers} and
 * their reminders in {@code yui_prompt_reminders}.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class PromptPersistenceAdapter implements PromptPersistence {
	private final @NotNull PromptRepository prompts;

	@Override
	public void save(@NotNull Stored prompt) {
		prompts.save(new PromptEntity(prompt));
	}

	@Override
	public void remove(@NotNull String key) {
		prompts.deleteById(key);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull List<Stored> all() {
		return prompts.findAll().stream().map(PromptEntity::toStored).toList();
	}
}
