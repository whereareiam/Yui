package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.authority.PendingChanges;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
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

	@Override
	public void review(@NotNull IReplyCallback interaction, @NotNull Fluctlight user) {
		if (!confirmers.allow(interaction.getMember(), user)) {
			reply(interaction, texts.resolve(MESSAGES.denied(), user));
			return;
		}

		List<Pending> waiting = pending.waiting();
		if (waiting.isEmpty()) {
			reply(interaction, texts.resolve(MESSAGES.none(), user));
			return;
		}

		dialogs.open(interaction, user, new PendingDialog(waiting, decisions::apply, lines, texts, embeds));
	}

	@ComponentListener(REVIEW)
	public void onReview(@NotNull Fluctlight user, @NotNull ButtonInteractionEvent event) {
		review(event, user);
	}

	private void reply(IReplyCallback interaction, String text) {
		interaction.replyEmbeds(embeds.info().setDescription(text).build()).setEphemeral(true).queue();
	}
}
