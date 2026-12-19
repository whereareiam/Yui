package me.whereareiam.yui.common.config.template.style;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Yui's own kinds of embed, each in one of its palette colours, with the author and footer texts of
 * {@code messages/<locale>/embeds.yml}; the primary kind carries a timestamp.
 */
@Component
public class EmbedsTemplate implements DefaultsProvider<EmbedStyle> {
	@Override
	public EmbedStyle supply(EmbedStyle style) {
		Embed primary = kind("primary", "brand");
		primary.setTimestamp(true);

		Map<String, Embed> embeds = new LinkedHashMap<>(style.all());
		embeds.put("primary", primary);

		embeds.put("secondary", kind("secondary", "sand"));
		embeds.put("success", kind("success", "green"));
		embeds.put("warning", kind("warning", "amber"));
		embeds.put("error", kind("error", "red"));
		embeds.put("info", kind("info", "blue"));

		return new EmbedStyle(embeds);
	}

	// The kind's author and footer are its texts, which a server writes or leaves empty to leave them out.
	private static Embed kind(String name, String color) {
		Embed embed = new Embed();
		embed.setColor(StyleColor.named(color));

		Embed.Author author = new Embed.Author();
		author.setName("{@embeds." + name + ".author}");
		embed.setAuthor(author);

		Embed.Footer footer = new Embed.Footer();
		footer.setText("{@embeds." + name + ".footer}");
		embed.setFooter(footer);

		return embed;
	}
}
