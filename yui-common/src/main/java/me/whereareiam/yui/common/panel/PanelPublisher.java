package me.whereareiam.yui.common.panel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.PanelMessage;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.persistence.core.PanelPersistence;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.panel.PanelKind;
import me.whereareiam.yui.common.panel.draw.PanelDigest;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.exceptions.ErrorHandler;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Puts panels into Discord and remembers their messages: posts one, edits it in place when it changed, moves it to the
 * bottom, pins it, deletes it. A panel's message is read once after Yui started, to post it again when someone deleted
 * it meanwhile; afterwards Yui trusts what it remembers, edits only on a changed digest, and hears of a deletion as it
 * happens. A panel in an archived or locked thread is left alone until the thread opens again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PanelPublisher {
	private final Set<String> confirmed = ConcurrentHashMap.newKeySet();

	private final @NotNull HomeGuild home;
	private final @NotNull PanelPersistence persistence;
	private final @NotNull PanelRenderer renderer;

	/**
	 * Posts a panel, or edits its message when what it shows changed, or posts it in its new channel and deletes the
	 * old message when its channel changed.
	 *
	 * @param kept the panel
	 */
	public void publish(@NotNull KeptPanel kept) {
		Panel panel = kept.getPanel();
		Optional<GuildMessageChannel> channel = open(panel);
		Optional<MessageCreateData> drawn = channel.flatMap(ignored -> draw(kept));
		if (drawn.isEmpty()) return;

		MessageCreateData message = drawn.get();
		String digest = PanelDigest.of(message, panel.getPlacement().getKind());
		Optional<PanelMessage> row = persistence.message(panel.getId());
		if (row.isPresent() && row.get().getChannel() != panel.getChannel()) {
			forget(row.get());
			row = Optional.empty();
		}

		if (row.isEmpty()) {
			send(panel, channel.get(), message, digest);
			return;
		}

		if (confirmed.contains(panel.getId())) edit(panel, channel.get(), row.get(), message, digest);
		else confirm(panel, channel.get(), row.get(), message, digest);
	}

	/**
	 * Posts a panel again at the bottom of its channel and deletes its old message.
	 *
	 * @param kept the panel
	 */
	public void move(@NotNull KeptPanel kept) {
		Panel panel = kept.getPanel();
		Optional<GuildMessageChannel> channel = open(panel);
		Optional<MessageCreateData> drawn = channel.flatMap(ignored -> draw(kept));
		if (drawn.isEmpty()) return;

		persistence.message(panel.getId()).ifPresent(this::forget);
		send(panel, channel.get(), drawn.get(), PanelDigest.of(drawn.get(), panel.getPlacement().getKind()));
	}

	/**
	 * Posts a panel again whose message someone deleted.
	 *
	 * @param kept the panel
	 */
	public void deleted(@NotNull KeptPanel kept) {
		persistence.forget(kept.getPanel().getId());
		confirmed.remove(kept.getPanel().getId());
		publish(kept);
	}

	/**
	 * Deletes a panel's message and forgets it.
	 *
	 * @param id the panel's id
	 */
	void delete(@NotNull String id) {
		persistence.message(id).ifPresent(posted -> {
			forget(posted);
			log.info("[Panels] Deleted {}, no longer kept", id);
		});
	}

	// Read once since Yui started: a message deleted while Yui was away is posted again.
	private void confirm(Panel panel, GuildMessageChannel channel, PanelMessage posted, MessageCreateData message, String digest) {
		channel.retrieveMessageById(posted.getMessage()).queue(
				existing -> {
					confirmed.add(panel.getId());
					pin(panel, existing);
					if (!digest.equals(posted.getDigest())) edit(panel, channel, posted, message, digest);
				},
				failed(panel, "read").handle(ErrorResponse.UNKNOWN_MESSAGE, gone -> send(panel, channel, message, digest))
		);
	}

	private void edit(Panel panel, GuildMessageChannel channel, PanelMessage posted, MessageCreateData message, String digest) {
		if (digest.equals(posted.getDigest())) return;

		MessageEditBuilder edit = MessageEditBuilder.fromCreateData(message).setAllowedMentions(List.of());
		channel.editMessageById(posted.getMessage(), edit.build()).queue(
				edited -> {
					save(panel, edited.getIdLong(), digest);
					pin(panel, edited);
					log.info("[Panels] Edited {} in place", panel.getId());
				},
				failed(panel, "edit").handle(ErrorResponse.UNKNOWN_MESSAGE, gone -> send(panel, channel, message, digest))
		);
	}

	// A thread archived or locked since is left alone, its message as it is.
	private ErrorHandler failed(Panel panel, String doing) {
		return new ErrorHandler(failure -> log.warn("[Panels] Cannot {} the message of {}: {}", doing, panel.getId(), failure.getMessage()))
				.ignore(ErrorResponse.ILLEGAL_OPERATION_ARCHIVED_THREAD, ErrorResponse.THREAD_LOCKED);
	}

	private Optional<MessageCreateData> draw(KeptPanel kept) {
		Panel panel = kept.getPanel();
		List<MessageEmbed> shown = renderer.embeds(panel);
		if (shown.isEmpty()) {
			log.warn("[Panels] {} shows nothing yet, no title or description in any language or no embed drawn; it is not posted",
					panel.getId());
			return Optional.empty();
		}
		if (shown.size() > PanelDrawing.MAX_EMBEDS) {
			log.warn("[Panels] {} draws {} embeds, a message holds {}; it is not posted",
					panel.getId(), shown.size(), PanelDrawing.MAX_EMBEDS);
			return Optional.empty();
		}

		return Optional.of(renderer.message(kept, shown));
	}

	private void send(Panel panel, GuildMessageChannel channel, MessageCreateData message, String digest) {
		channel.sendMessage(message).queue(
				sent -> {
					save(panel, sent.getIdLong(), digest);
					pin(panel, sent);
					log.info("[Panels] Posted {} in #{}", panel.getId(), channel.getName());
				},
				failure -> log.warn("[Panels] Cannot post {} in #{}: {}", panel.getId(), channel.getName(), failure.getMessage())
		);
	}

	// A pinned panel's message is pinned, any other's is not.
	private void pin(Panel panel, Message message) {
		boolean pinned = panel.getPlacement().getKind() == PanelKind.PINNED;
		if (pinned == message.isPinned()) return;

		(pinned ? message.pin() : message.unpin()).queue(
				null,
				failure -> log.warn("[Panels] Cannot {} {}: {}", pinned ? "pin" : "unpin", panel.getId(), failure.getMessage())
		);
	}

	private void save(Panel panel, long message, String digest) {
		persistence.save(new PanelMessage(panel.getId(), panel.getChannel(), message, digest));
		confirmed.add(panel.getId());
	}

	// Forgotten first, so the deletion Discord reports is not taken for one by hand.
	private void forget(PanelMessage posted) {
		persistence.forget(posted.getPanel());
		confirmed.remove(posted.getPanel());

		GuildMessageChannel channel = channel(posted.getChannel());
		if (channel == null) return;

		channel.deleteMessageById(posted.getMessage()).queue(
				null,
				new ErrorHandler(failure -> log.warn("[Panels] Cannot delete the old message of {}: {}",
						posted.getPanel(), failure.getMessage())).ignore(ErrorResponse.UNKNOWN_MESSAGE)
		);
	}

	// The panel's channel, unless Yui cannot see it or it is a thread that is archived or locked now.
	private Optional<GuildMessageChannel> open(Panel panel) {
		GuildMessageChannel channel = channel(panel.getChannel());
		if (channel == null) {
			log.info("[Panels] {} names the channel {}, which Yui cannot see now, such as an archived thread; it is left alone",
					panel.getId(), panel.getChannel());
			return Optional.empty();
		}
		if (channel instanceof ThreadChannel thread && (thread.isArchived() || thread.isLocked())) {
			log.debug("[Panels] {} is in a thread that is archived or locked; it is left alone", panel.getId());
			return Optional.empty();
		}

		return Optional.of(channel);
	}

	// A channel of the server Yui keeps, while Discord gives it.
	private @Nullable GuildMessageChannel channel(long id) {
		Guild guild = home.guild();

		return guild == null ? null : guild.getChannelById(GuildMessageChannel.class, id);
	}
}
