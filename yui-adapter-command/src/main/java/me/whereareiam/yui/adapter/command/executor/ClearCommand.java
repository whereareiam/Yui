package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * {@code /clear <user>}: wipes a member's profile and starts it afresh, once the one who asked confirms. A member
 * cannot clear their own profile.
 */
@Component
@RequiredArgsConstructor
public class ClearCommand {
	private static final CommandMessages.Clear MESSAGES = new GeneratedCommandMessages().clear();
	private static final CommandErrorMessages ERRORS = new GeneratedCommandErrorMessages();

	private final @NotNull FluctlightService fluctlightService;
	private final @NotNull DialogService dialogs;
	private final @NotNull Replies replies;
	private final @NotNull TextService texts;

	@Definition("clear")
	@Command("clear <user>")
	public void onCommand(@NotNull Interaction interaction, @Argument("user") @NotNull Fluctlight target) {
		Fluctlight executor = interaction.getFluctlight();
		if (target.getId() == executor.getId()) {
			replies.error(interaction.getReplyCallback(), ERRORS.validation().sameUser());
			return;
		}

		String id = String.valueOf(target.getId());
		dialogs.confirm(interaction.getReplyCallback(), executor, Confirmation.builder()
				.title(texts.resolve(MESSAGES.confirmation().title(), executor))
				.text(texts.resolve(MESSAGES.confirmation().description(target.getAsMention(), id), executor))
				.onConfirm(() -> clear(target.getId(), executor))
				.build());
	}

	// The profile as it is when the executor confirms; one gone since fails, and the executor reads why.
	private CompletableFuture<String> clear(long target, Fluctlight executor) {
		return fluctlightService.get(target)
				.map(fluctlightService::clear)
				.map(cleared -> texts.resolve(MESSAGES.success(cleared.getAsMention(), String.valueOf(cleared.getId())), executor))
				.map(CompletableFuture::completedFuture)
				.orElseGet(() -> CompletableFuture.failedFuture(new IllegalStateException(texts.resolve(ERRORS.exception(), executor))));
	}
}
