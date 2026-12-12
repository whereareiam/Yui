package me.whereareiam.yui.common.panel.draw;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.type.panel.PanelKind;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponent;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * A digest of what a panel's message shows and how it is placed, so Yui edits the message only when it changed.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PanelDigest {
	/**
	 * @param message a panel's message
	 * @param kind    how the panel is placed, since a pinned panel's message is pinned
	 * @return a digest of its embeds, its controls and its placement
	 */
	public static @NotNull String of(@NotNull MessageCreateData message, @NotNull PanelKind kind) {
		StringBuilder shown = new StringBuilder(kind.name());
		message.getEmbeds().forEach(embed -> shown.append(embed.toData()));
		message.getComponents().stream()
				.flatMap(row -> row.asActionRow().getComponents().stream())
				.forEach(control -> shown.append(describe(control)));

		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(shown.toString().getBytes(StandardCharsets.UTF_8));

			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("Every Java has SHA-256", e);
		}
	}

	private static String describe(ActionRowChildComponent control) {
		if (control instanceof Button button) return button.getCustomId() + button.getStyle() + button.getLabel();
		if (control instanceof EntitySelectMenu picker)
			return picker.getCustomId() + picker.getPlaceholder() + picker.getEntityTypes() + picker.getMinValues() + picker.getMaxValues();
		if (!(control instanceof StringSelectMenu menu)) return control.getType().name();

		StringBuilder described = new StringBuilder(menu.getCustomId()).append(menu.getPlaceholder()).append(menu.getMaxValues());
		menu.getOptions().forEach(option -> described.append(option.getValue()).append(option.getLabel()));

		return described.toString();
	}
}
