package me.whereareiam.yui.common.permission.type.interaction;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.result.Outcome;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code channels: "123..."}: the interaction happened in one of the listed channels, by id.
 */
@Component
public final class ChannelsCondition implements ConditionType.Single<Interaction, ChannelsCondition.Settings> {
	/**
	 * The condition's settings, as Conditia reads them from its line.
	 */
	@Getter
	public static final class Settings {
		/**
		 * The ids of the channels the interaction may happen in.
		 */
		private final @NotNull List<String> channels;

		@JsonCreator
		private Settings(@JsonProperty("channels") @NotNull List<String> channels) {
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
		return Outcome.when(subject.getChannel() != null && settings.getChannels().contains(subject.getChannel().getId()));
	}
}
