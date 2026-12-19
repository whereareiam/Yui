package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.authority.PendingChanges;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.common.authority.pending.ChannelsMessages;
import me.whereareiam.yui.common.authority.pending.GeneratedChannelsMessages;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingLines;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Opens the waiting changes for review, for {@code /yui authority pending} and the confirmations channel's Review button.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingReview implements PendingChanges {
	/**
	 * The path of the Review button. It carries nothing, so it works after a restart too.
	 */
	static final String REVIEW = "authority_review";
	private static final ChannelsMessages.Pending MESSAGES = new GeneratedChannelsMessages().pending();

	private final @NotNull PendingQueue pending;
	private final @NotNull PendingDecisions decisions;
	private final @NotNull PendingLines lines;
	private final @NotNull Confirmers confirmers;
	private final @NotNull DialogService dialogs;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull Replies replies;

	@Override
	public void review(@NotNull IReplyCallback interaction, @NotNull Fluctlight user) {
		confirmers.allow(interaction).whenComplete((allowed, failure) -> {
			if (failure != null) log.warn("[Authority] Could not check whether {} may confirm: {}", user.getId(), failure.getMessage());
			if (failure == null && allowed) open(interaction, user);
			else replies.warning(interaction, MESSAGES.denied());
		});
	}

	private void open(IReplyCallback interaction, Fluctlight user) {
		List<Pending> waiting = pending.waiting();
		if (waiting.isEmpty()) {
			replies.info(interaction, MESSAGES.none());
			return;
		}

		dialogs.open(interaction, user, new PendingDialog(waiting, decisions::apply, lines, texts, embeds));
	}

	@ComponentListener(REVIEW)
	public void onReview(@NotNull Fluctlight user, @NotNull ButtonInteractionEvent event) {
		review(event, user);
	}
}
