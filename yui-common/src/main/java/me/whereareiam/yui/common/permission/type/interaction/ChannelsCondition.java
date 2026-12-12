package me.whereareiam.yui.common.permission.type.interaction;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code channels: support}: the interaction happened in one of the listed channels, each an Atlas name or an id.
 */
@Component
@RequiredArgsConstructor
public final class ChannelsCondition implements ConditionType.Single<Interaction, ChannelsCondition.Settings> {
	private final @NotNull Atlas atlas;

	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The channels the interaction may happen in.
		 */
		private final @NotNull List<ChannelRef> channels;

		@JsonCreator
		private Settings(@JsonProperty("channels") @NotNull List<ChannelRef> channels) {
			this.channels = channels;
		}
	}

	@Override
	public @NotNull String name() {
		return "channels";
	}

	@Override
	public @NotNull Class<Interaction> subject() {
		return Interaction.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Interaction subject, @NotNull Settings settings) {
		if (subject.getChannel() == null) return Outcome.when(false);

		long channel = subject.getChannel().getIdLong();
		return Outcome.when(settings.getChannels().stream().anyMatch(listed -> atlas.ids(listed).contains(channel)));
	}
}
