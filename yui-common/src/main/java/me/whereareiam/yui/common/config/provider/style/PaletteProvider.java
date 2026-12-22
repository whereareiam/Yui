package me.whereareiam.yui.common.config.provider.style;

import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import me.whereareiam.yui.common.config.template.style.PaletteTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Reads {@code style/palette.yml}: the named colours embeds and other styled messages refer to.
 * A colour the file leaves out takes the value of {@link PaletteTemplate}.
 */
@Component
public class PaletteProvider extends DefaultConfigProvider<Palette> {
	@Autowired
	private PaletteTemplate template;


	@Override
	protected @NotNull ConfigPath folder() {
		return super.folder().resolve(Constants.Structure.stylesDir);
	}

	@Override
	protected Palette load() {
		return read("palette", template.supply(new Palette()));
	}

	@Override
	public Class<Palette> getObjectType() {
		return Palette.class;
	}
}
