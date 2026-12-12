package me.whereareiam.yui.common.panel;

import lombok.Value;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelTexts;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * A panel as Yui keeps it: with its controls bound to their actions, in the panel's order, the translate button last
 * when its texts carry one.
 */
@Value
public class KeptPanel implements AutoCloseable {
	@NotNull Panel panel;

	/**
	 * Its controls' bindings, in the panel's order.
	 */
	@NotNull List<ActionBinding> controls;

	/**
	 * @param key the key of a used control, its place among the panel's controls
	 * @return its binding, empty for a key that names none, such as one of a panel since changed
	 */
	public @NotNull Optional<ActionBinding> control(@Nullable String key) {
		if (key == null || !key.matches("\\d{1,2}")) return Optional.empty();

		int index = Integer.parseInt(key);

		return index < controls.size() ? Optional.of(controls.get(index)) : Optional.empty();
	}

	/**
	 * @return its fixed texts, empty for a panel its owner draws
	 */
	public @NotNull Optional<PanelTexts> texts() {
		return panel.getContent() instanceof PanelTexts texts ? Optional.of(texts) : Optional.empty();
	}

	/**
	 * @return completes once every control was checked and the panel may be shown
	 */
	@NotNull CompletableFuture<Void> checked() {
		return CompletableFuture.allOf(controls.stream()
				.map(control -> control.checked().toCompletableFuture())
				.toArray(CompletableFuture[]::new));
	}

	@Override
	public void close() {
		controls.forEach(ActionBinding::close);
	}
}
