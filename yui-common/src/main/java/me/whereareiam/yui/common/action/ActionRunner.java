package me.whereareiam.yui.common.action;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.exception.command.RequirementFailedException;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.PermissionParts;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;
import java.util.Optional;

/**
 * Runs the action of a used button or menu: the control's requirements first, then the action with its input, found
 * anew on every use so a plugin that restarted is called as it runs now. Whatever stops it is answered in a reply only
 * the member sees.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ActionRunner {
	private static final ActionMessages MESSAGES = new GeneratedActionMessages();

	private final @NotNull ActionRegistry registry;
	private final @NotNull ActionInputs inputs;
	private final @NotNull TextService texts;
	private final @NotNull Replies replies;

	/**
	 * @param control a button or menu
	 * @return its own label when that text is written, else its action's
	 */
	@NotNull Message label(@NotNull ActionControl control) {
		Message own = control.getLabel();
		if (own != null && texts.has(own)) return own;

		return ActionRegistry.label(control.getAction());
	}

	void run(@NotNull CheckedBinding binding, @NotNull ActionContext context) {
		Optional<DeferredPlace> requires = binding.requires();
		Optional<ActionRegistry.Offered<?>> action = registry.find(binding.getControl().getAction());
		if (requires.isEmpty() || action.isEmpty()) {
			refuse(context, MESSAGES.problem().unavailable());
			return;
		}

		Verdict verdict = requires.get().check(situation(context)).toCompletableFuture().join();
		if (!verdict.passed()) {
			refuse(context, RequirementFailedException.reason(verdict, texts).orElse(MESSAGES.problem().denied()));
			return;
		}

		call(binding, action.get(), context);
	}

	// The input is read anew: the action's plugin may have restarted with another input since the control was checked.
	private <I> void call(CheckedBinding binding, ActionRegistry.Offered<I> action, ActionContext context) {
		Optional<Map<String, Object>> with = binding.input(context);
		if (with.isEmpty()) {
			refuse(context, MESSAGES.problem().unavailable());
			return;
		}

		I input;
		try {
			input = inputs.read(binding.getPlace(), action, with.get());
		} catch (IllegalArgumentException changed) {
			log.warn("[Actions] {} no longer fits {}: {}", binding.getPlace(), action.qualified(), changed.getMessage());
			refuse(context, MESSAGES.problem().unavailable());
			return;
		}

		try {
			action.getCall().call(context, input);
		} catch (InvocationTargetException failure) {
			if (failure.getCause() instanceof ActionRefusedException refused) {
				refuse(context, refused.getReason());
				return;
			}

			log.error("[Actions] {} failed", action.qualified(), failure.getCause());
			refuse(context, MESSAGES.problem().failed());
		} catch (IllegalAccessException failure) {
			log.error("[Actions] {} cannot be called", action.qualified(), failure);
			refuse(context, MESSAGES.problem().failed());
		}
	}

	private Situation situation(ActionContext context) {
		IReplyCallback interaction = context.getInteraction();
		Actor actor = new Actor(interaction.getUser(), interaction.getMember(), context.getMember());

		return Situation.of(PermissionParts.ACTOR, actor).and(PermissionParts.INTERACTION, interaction);
	}

	private void refuse(ActionContext context, Message reason) {
		replies.warning(context.getInteraction(), reason);
	}
}
