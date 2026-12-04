package me.whereareiam.yui.common.config.provider.style;

import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import me.whereareiam.yui.common.config.template.style.EmbedsTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Reads {@code style/embeds.yml}: how each kind of embed (primary, error, success and so on) looks, its colour and
 * decoration. A kind the file leaves out takes the value of {@link EmbedsTemplate}.
 */
@Component
public class EmbedsProvider extends DefaultConfigProvider<EmbedStyle> {
	@Autowired
	private EmbedsTemplate template;

	@Autowired
	@Qualifier("stylesPath")
	private Path stylesPath;

	@Override
	protected @NotNull Path folder() {
		return stylesPath;
	}

	@Override
	protected EmbedStyle load() {
		return read("embeds", template.supply(new EmbedStyle()));
	}

	@Override
	public Class<EmbedStyle> getObjectType() {
		return EmbedStyle.class;
	}
}
