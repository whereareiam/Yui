package me.whereareiam.yui.common.config.provider.style;

import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import me.whereareiam.yui.common.config.template.style.PaletteTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Reads {@code style/palette.yml}: the named colours embeds and other styled messages refer to.
 * A colour the file leaves out takes the value of {@link PaletteTemplate}.
 */
@Component
public class PaletteProvider extends DefaultConfigProvider<Palette> {
	@Autowired
	private PaletteTemplate template;

	@Autowired
	@Qualifier("stylesPath")
	private Path stylesPath;

	@Override
	protected @NotNull Path folder() {
		return stylesPath;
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
