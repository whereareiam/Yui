package me.whereareiam.yui.common.action;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import net.dv8tion.jda.api.entities.IMentionable;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.components.selections.EntitySelectInteraction;
import net.dv8tion.jda.api.interactions.components.selections.StringSelectInteraction;
import net.dv8tion.jda.api.interactions.modals.ModalInteraction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.stream.Collectors;

/**
 * A button or menu bound by {@link DefaultActionService}: its requirements' place once it was checked.
 */
@RequiredArgsConstructor
final class CheckedBinding implements ActionBinding {
	@Getter
	private final @NotNull String place;

	@Getter
	private final @NotNull ActionControl control;

	private final @NotNull ActionRunner runner;
	private final CompletableFuture<Void> checked = new CompletableFuture<>();
	private volatile @Nullable DeferredPlace requires;
	private volatile boolean closed;

	@Override
	public @NotNull Message label() {
		return runner.label(control);
	}

	@Override
	public @NotNull CompletionStage<Void> checked() {
		return checked.minimalCompletionStage();
	}

	@Override
	public void run(@NotNull ActionContext context) {
		runner.run(this, context);
	}

	/**
	 * @return its requirements' place, empty until it was checked or once it is closed
	 */
	@NotNull Optional<DeferredPlace> requires() {
		return closed ? Optional.empty() : Optional.ofNullable(requires);
	}

	/**
	 * @param context where the control was used
	 * @return the action's input as written: the control's {@code with:}, with a menu's chosen values or a picker's picked
	 * ids beside it, or a form's values by their fields' ids; empty when what was chosen is no longer among the options
	 */
	@NotNull Optional<Map<String, Object>> input(@NotNull ActionContext context) {
		IReplyCallback interaction = context.getInteraction();
		if (interaction instanceof ModalInteraction form) return Optional.of(filled(form));

		return switch (control) {
			case ActionButton button -> Optional.of(button.getWith());
			case ActionMenu menu -> chosen(menu, interaction);
			case ActionPicker picker -> picked(picker, interaction);
		};
	}

	private Map<String, Object> filled(ModalInteraction form) {
		Map<String, Object> input = new LinkedHashMap<>(control.getWith());
		form.getValues().forEach(value -> input.put(value.getCustomId(), value.getAsString()));

		return input;
	}

	private static Optional<Map<String, Object>> chosen(ActionMenu menu, IReplyCallback interaction) {
		if (!(interaction instanceof StringSelectInteraction select) || select.getValues().isEmpty()) return Optional.empty();

		Set<String> offered = menu.getOptions().stream().map(ActionMenu.Option::getValue).collect(Collectors.toSet());
		if (!offered.containsAll(select.getValues())) return Optional.empty();

		return Optional.of(ActionInputs.with(menu.getWith(), menu.getInput(), menu.getMax(), select.getValues()));
	}

	private static Optional<Map<String, Object>> picked(ActionPicker picker, IReplyCallback interaction) {
		if (!(interaction instanceof EntitySelectInteraction select) || select.getValues().isEmpty()) return Optional.empty();

		List<String> ids = select.getValues().stream().map(IMentionable::getId).toList();

		return Optional.of(ActionInputs.with(picker.getWith(), picker.getInput(), picker.getMax(), ids));
	}

	void checked(@NotNull DeferredPlace place) {
		if (closed) {
			place.close();
			return;
		}

		requires = place;
		checked.complete(null);
	}

	void failed(@NotNull IllegalArgumentException problem) {
		checked.completeExceptionally(problem);
	}

	@Override
	public void close() {
		closed = true;
		DeferredPlace place = requires;
		if (place != null) place.close();
	}
}
