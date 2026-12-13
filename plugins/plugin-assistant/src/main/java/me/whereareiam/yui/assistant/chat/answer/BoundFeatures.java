package me.whereareiam.yui.assistant.chat.answer;

import lombok.Value;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.yui.assistant.tool.ReactionFeature;
import me.whereareiam.yui.assistant.tool.ServerEmojis;
import me.whereareiam.yui.assistant.tool.StaffFeature;
import me.whereareiam.yui.assistant.tool.StickerFeature;
import net.dv8tion.jda.api.entities.sticker.GuildSticker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * An agent's features for one message, and its staff help, reactions, emojis and stickers among them, which tell after
 * the answer whether staff help was offered, whether the agent reacted, how its emojis are written and which sticker
 * goes with it; and the watch of the member's standing, which calls for help when the answer let it fall into the
 * alert's band.
 */
@Value
public class BoundFeatures {
	@NotNull List<AgentFeature> features;
	@Nullable StaffFeature staff;
	@Nullable ReactionFeature reactions;
	@Nullable StandingWatch standing;
	@Nullable ServerEmojis emojis;
	@Nullable StickerFeature stickers;

	/**
	 * @return whether the agent reacted to the message while answering
	 */
	public boolean reacted() {
		return reactions != null && reactions.reacted();
	}

	/**
	 * @return the sticker the agent chose to go with its answer, if it did
	 */
	public @NotNull Optional<GuildSticker> sticker() {
		return stickers == null ? Optional.empty() : stickers.chosen();
	}

	/**
	 * @param answer the agent's answer
	 * @return the answer as it is posted, with the server's emojis written in
	 */
	public @NotNull String written(@NotNull String answer) {
		return emojis == null ? answer : emojis.written(answer);
	}
}
