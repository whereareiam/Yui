package me.whereareiam.yui.common.service;

import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import me.whereareiam.yui.api.util.style.StyleKit;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StyleKitReloadService implements Reloadable {
	private final ObjectProvider<Palette> palette;
	private final ObjectProvider<EmbedStyle> embedStyle;
	private final StyleKit styleKit;
	private final TextService texts;

	@Autowired
	public StyleKitReloadService(
			ObjectProvider<Palette> palette,
			ObjectProvider<EmbedStyle> embedStyle,
			Registry<Reloadable> reloadableRegistry,
			StyleKit styleKit,
			TextService texts
	) {
		this.palette = palette;
		this.embedStyle = embedStyle;
		this.styleKit = styleKit;
		this.texts = texts;

		reloadableRegistry.register(this);
	}

	@Override
	public void reload() {
		styleKit.init(palette.getObject(), embedStyle.getObject(), texts);
	}
}
