package me.whereareiam.yui.identica.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.identica.connection.model.NetworkEvent;
import me.whereareiam.yui.identica.message.GeneratedLinkMessages;
import me.whereareiam.yui.identica.message.LinkMessages;
import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The replies of members who entered a code and now confirm it in the game, to tell them there how it ended. A reply can
 * be changed for a quarter of an hour, and is lost with a restart; the link itself is not.
 */
@Component
@RequiredArgsConstructor
class WaitingLinks {
	private static final LinkMessages.Result MESSAGES = new GeneratedLinkMessages().result();
	private static final Duration CHANGEABLE = Duration.ofMinutes(14);

	private final @NotNull Embeds embeds;
	private final @NotNull TextService texts;
	private final @NotNull Scheduler scheduler;
	private final @NotNull Map<String, InteractionHook> replies = new ConcurrentHashMap<>();

	void add(@NotNull String network, long member, @NotNull InteractionHook reply) {
		replies.put(key(network, member), reply);
		scheduler.after("identica-link-reply", CHANGEABLE, () -> replies.remove(key(network, member), reply));
	}

	void remove(@NotNull String network, long member) {
		replies.remove(key(network, member));
	}

	/**
	 * Tells the member to confirm in the game, unless they did before the network's answer was read.
	 *
	 * @param network the network
	 * @param member  the member
	 * @param account the account's name
	 */
	void asked(@NotNull String network, long member, @NotNull String account) {
		show(replies.get(key(network, member)), embeds.info(), MESSAGES.confirmInGame(account), member);
	}

	@EventListener
	public void onTold(@NotNull NetworkEvent.Told told) {
		switch (told.message()) {
			case NetworkMessage.LinkCreated link ->
					ended(told.network(), link.user(), embeds.success(), MESSAGES.linked(link.account().getName()));
			case NetworkMessage.LinkDeclined link ->
					ended(told.network(), link.user(), embeds.warning(), MESSAGES.declined(link.account().getName()));
			default -> {
			}
		}
	}

	private void ended(String network, long member, EmbedBuilder embed, Message text) {
		show(replies.remove(key(network, member)), embed, text, member);
	}

	private void show(@Nullable InteractionHook reply, EmbedBuilder embed, Message text, long reader) {
		if (reply != null) reply.editOriginalEmbeds(embed.setDescription(texts.resolve(text, reader)).build()).queue();
	}

	private static String key(String network, long member) {
		return network + " " + member;
	}
}
