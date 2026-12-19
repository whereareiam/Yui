package me.whereareiam.yui.api.type.panel;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.embed.Embeds;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * The embed of {@code style/embeds.yml} a panel's texts are drawn with: its colour, author and footer.
 *
 * <pre>{@code
 * EmbedBuilder embed = PanelStyle.INFO.embed(embeds).setDescription(text);
 * }</pre>
 */
@RequiredArgsConstructor
public enum PanelStyle {
	@JsonProperty("primary")
	PRIMARY(Embeds::primary),

	@JsonProperty("secondary")
	SECONDARY(Embeds::secondary),

	@JsonProperty("success")
	SUCCESS(Embeds::success),

	@JsonProperty("warning")
	WARNING(Embeds::warning),

	@JsonProperty("error")
	ERROR(Embeds::error),

	@JsonProperty("info")
	INFO(Embeds::info);

	private final @NotNull Function<Embeds, EmbedBuilder> start;

	/**
	 * @param embeds Yui's embeds
	 * @return a new embed in this style
	 */
	public @NotNull EmbedBuilder embed(@NotNull Embeds embeds) {
		return start.apply(embeds);
	}
}
