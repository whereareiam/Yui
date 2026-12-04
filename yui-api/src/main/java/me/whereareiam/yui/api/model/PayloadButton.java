package me.whereareiam.yui.api.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import org.jetbrains.annotations.NotNull;

/**
 * A button made by the interaction service together with the payload it carries. The payload stays with Yui, keyed
 * by the button's id, and comes back to the listener of the button's path when a member clicks it.
 */
@Getter
@AllArgsConstructor
public class PayloadButton {
	private final @NotNull Button button;
	private final @NotNull String payload;
}
