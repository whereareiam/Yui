package me.whereareiam.yui.api.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.AccessLevel;
import lombok.Getter;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * Base of a plugin's configuration providers: reads a file of the plugin's folder ({@code plugins/<id>/}) and reads it
 * again on {@code /reload} while the plugin runs.
 *
 * <pre>{@code
 * @Component
 * public class SettingsProvider extends PluginConfigProvider<OnboardingSettings> {
 *     protected OnboardingSettings load() {
 *         return read("settings", new OnboardingSettings());
 *     }
 *
 *     public Class<OnboardingSettings> getObjectType() {
 *         return OnboardingSettings.class;
 *     }
 * }
 * }</pre>
 *
 * @param <T> the model the file is written in
 */
public abstract class PluginConfigProvider<T> extends ConfigProvider<T> {
	@Autowired
	private ExtensionContext extension;

	/**
	 * The reader, to read a default written in code ({@link ConfigReader#parse}).
	 */
	@Autowired
	@Getter(AccessLevel.PROTECTED)
	private @NotNull ConfigReader reader;

	@Autowired
	private Registry<Reloadable> reloadables;

	@PostConstruct
	private void register() {
		reloadables.register(this);
	}

	@PreDestroy
	private void unregister() {
		reloadables.unregister(this);
	}

	/**
	 * @param name     the file's name inside the plugin's folder, without extension, such as {@code settings}
	 * @param defaults the values a missing setting takes
	 * @return the file's content, completed by the defaults
	 */
	protected @NotNull T read(@NotNull String name, @NotNull T defaults) {
		return reader.read(extension.dataFolder().resolve(name), defaults);
	}

	/**
	 * @param name  the file's name inside the plugin's folder, without extension, such as {@code topics}
	 * @param value the type of each entry
	 * @return the entries of a file whose top level is a map, in the file's order
	 */
	protected <V> @NotNull Map<String, V> readMap(@NotNull String name, @NotNull Class<V> value) {
		return reader.readMap(extension.dataFolder().resolve(name), value);
	}
}
