package me.whereareiam.yui.common.message;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.TextService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Yui's texts: the defaults each module's jar carries for the messages it declares, under {@code messages/<locale>/},
 * which a server writes to change or translate them.
 */
@Configuration
public class MessageConfiguration {
	/**
	 * The locale of the defaults, which every reader's chain ends with.
	 */
	static final Locale ENGLISH = Locale.forLanguageTag("en-US");

	static final Configura TEXTS = Configura.builder().format(Format.YAML).build();

	@Bean
	public DeclaredTexts apiTexts() {
		return new DeclaredTexts(TextService.class);
	}

	@Bean
	public DeclaredTexts commonTexts() {
		return new DeclaredTexts(MessageConfiguration.class);
	}

	/**
	 * @return the syntax of Yui's texts and of text written in its configs: ICU MessageFormat with references
	 */
	@Bean
	public Syntax syntax() {
		return new IcuSyntax();
	}

	@Bean(destroyMethod = "close")
	public Semantica semantica(List<DeclaredTexts> declared, Syntax syntax, @Qualifier("messagesPath") Path messages) {
		Semantica.Builder semantica = Semantica.builder()
				.syntax(syntax)
				.defaultLocale(ENGLISH);
		for (DeclaredTexts module : declared)
			semantica.layer(Layer.of(ClasspathSource.of(module.getAnchor(), TEXTS), Layer.DEFAULTS));

		return semantica.layer(Layer.of(FileSource.of(messages, TEXTS), Layer.OVERRIDES)).build();
	}
}
