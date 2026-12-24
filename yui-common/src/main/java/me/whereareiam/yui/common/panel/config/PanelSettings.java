package me.whereareiam.yui.common.panel.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.panel.type.PanelButtonStyle;
import me.whereareiam.yui.api.panel.type.PanelKind;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One panel of a file in {@code panels/}, by its name; its texts are {@code title}, {@code description},
 * {@code image}, an image's link, and {@code buttons.<n>}, under the same name in {@code messages/<locale>/panels/}, in
 * the file of the same path.
 *
 * <pre>{@code
 * rules:
 *   channel: rules
 *   kind: pinned
 *   translate: true
 *
 * chat-guide:
 *   channel: chat
 *   kind: newest
 *   newest:
 *     after: 15
 *     quiet: 2m
 *
 * help-guide:
 *   channel: help
 *   buttons:
 *     - action: tickets:open
 *       with:
 *         topic: socialismus
 *       requires:
 *         - audience: customer
 * }</pre>
 */
@Getter
@Builder
@Jacksonized
@AllArgsConstructor
public class PanelSettings {
	/**
	 * The channel it is posted in, an Atlas name or an id.
	 */
	private final @NotNull ChannelRef channel;

	@Builder.Default
	private final @NotNull PanelKind kind = PanelKind.KEPT;

	/**
	 * Whether the panel carries the button that shows it to a member in their language.
	 */
	private final boolean translate;

	/**
	 * The embed it is drawn with: one of {@code style/embeds.yml} by name, or one written in place.
	 */
	@Builder.Default
	private final @NotNull Embed style = Embed.of("primary");

	@Builder.Default
	private final @NotNull Newest newest = new Newest();

	/**
	 * The buttons under the panel that set off actions, in their order; their labels are {@code buttons.<index>} among
	 * the panel's texts, else the action's own.
	 */
	@Singular
	private final @NotNull List<ButtonSettings> buttons;

	/**
	 * When a panel kept as the newest moves to the bottom: after {@code after} messages, once the channel was quiet for
	 * {@code quiet}. Defaults: 15 messages, 2 minutes.
	 */
	@Getter
	public static class Newest {
		private final int after;
		private final @NotNull Duration quiet;

		public Newest() {
			this(15, Duration.ofMinutes(2));
		}

		@JsonCreator
		public Newest(@JsonProperty("after") int after, @JsonProperty("quiet") @NotNull Duration quiet) {
			this.after = Math.max(1, after);
			this.quiet = quiet;
		}
	}

	/**
	 * A button of a panel: the action it sets off by its full name ({@code tickets:open}), the action's input, read into
	 * the type the action takes, what the member who presses it must meet, the conditions of {@code commands.yml}, and how
	 * it looks.
	 */
	@Getter
	public static class ButtonSettings {
		private final @NotNull String action;
		private final @NotNull Map<String, Object> with;
		private final @NotNull Requirements requires;
		private final @Nullable PanelButtonStyle style;

		@JsonCreator
		public ButtonSettings(
				@JsonProperty(value = "action", required = true) @NotNull String action,
				@JsonProperty("with") @Nullable Map<String, Object> with,
				@JsonProperty("requires") @Nullable Requirements requires,
				@JsonProperty("style") @Nullable PanelButtonStyle style
		) {
			this.action = action;
			this.with = with == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(with));
			this.requires = requires == null ? Requirements.none() : requires;
			this.style = style;
		}
	}
}
