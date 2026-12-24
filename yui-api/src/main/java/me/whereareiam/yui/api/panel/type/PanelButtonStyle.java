package me.whereareiam.yui.api.panel.type;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.jetbrains.annotations.NotNull;

/**
 * How a button of a panel looks: the one to press first, one beside it, one that confirms, or one that takes something
 * away.
 */
@Getter
@RequiredArgsConstructor
public enum PanelButtonStyle {
	/**
	 * Blurple, for what the panel is there for.
	 */
	@JsonProperty("primary")
	PRIMARY(ButtonStyle.PRIMARY),
	/**
	 * Grey, for what stands beside it.
	 */
	@JsonProperty("secondary")
	SECONDARY(ButtonStyle.SECONDARY),
	/**
	 * Green.
	 */
	@JsonProperty("success")
	SUCCESS(ButtonStyle.SUCCESS),
	/**
	 * Red.
	 */
	@JsonProperty("danger")
	DANGER(ButtonStyle.DANGER);

	/**
	 * Discord's style of it.
	 */
	private final @NotNull ButtonStyle discord;
}
