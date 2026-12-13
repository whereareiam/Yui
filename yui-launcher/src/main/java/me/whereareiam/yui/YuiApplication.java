package me.whereareiam.yui;

import me.whereareiam.attache.platform.spring.config.AttacheProperties;
import me.whereareiam.attache.platform.spring.logging.SpringLoggingHelper;
import me.whereareiam.attache.platform.standalone.StandaloneLibraryManager;
import me.whereareiam.attache.type.VerbosityMode;
import me.whereareiam.chassis.exception.ExtensionException;
import me.whereareiam.yui.adapter.plugin.PluginLibraries;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.launcher.YuiLauncher;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Yui's Spring application: the context every module of Yui joins, and the beans of the application itself, its data
 * folder and the Attache library manager that loads its libraries. {@link YuiLauncher} starts it from
 * {@code Yui.jar} with the manager that loaded Yui's libraries; started on its own, as from an IDE, it makes one.
 *
 * <p>It scans Yui's implementation, {@code common} and the adapters, and never {@code api}: the configurations
 * there ({@code PluginBeans}, {@code PluginTables}) belong in a plugin's context, which {@code @Plugin} and
 * {@code @Tables} import them into.</p>
 */
@EnableAsync
@SpringBootApplication(scanBasePackages = {"me.whereareiam.yui.common", "me.whereareiam.yui.adapter"})
public class YuiApplication {
	// The name under which the library manager YuiLauncher made is handed to the context.
	private static final String LAUNCHER_LIBRARIES = "launcherLibraryManager";

	public static void main(String[] args) {
		SpringApplication.run(YuiApplication.class, args);
	}

	/**
	 * Starts Yui with the library manager that already loaded its libraries; {@link #attacheLibraryManager} takes it on
	 * instead of making one.
	 *
	 * @param args      the program's arguments
	 * @param libraries the manager that loaded Yui's libraries
	 */
	public static void run(@NotNull String[] args, @NotNull StandaloneLibraryManager libraries) {
		SpringApplication application = new SpringApplication(YuiApplication.class);
		application.addInitializers(context -> context.getBeanFactory().registerSingleton(LAUNCHER_LIBRARIES, libraries));

		application.run(args);
	}

	/**
	 * Downloads the libraries of every plugin in Yui's {@code plugins/} folder without starting Yui, once Yui's own
	 * libraries are loaded.
	 *
	 * @throws IOException        when the folder cannot be read
	 * @throws ExtensionException when a plugin cannot be read, its dependencies are missing, or a library of it cannot be
	 *                            downloaded
	 */
	public static void fetchPluginLibraries() throws IOException, ExtensionException {
		Path data = dataFolder();

		new PluginLibraries(data).fetch(data.resolve(Constants.Structure.pluginsDir));
	}

	@Bean("attacheLibraryManager")
	@Primary
	public StandaloneLibraryManager attacheLibraryManager(
			Environment environment,
			@Qualifier(LAUNCHER_LIBRARIES) ObjectProvider<StandaloneLibraryManager> launched
	) {
		AttacheProperties properties = Binder.get(environment)
				.bind("attache", AttacheProperties.class)
				.orElseGet(AttacheProperties::new);

		StandaloneLibraryManager manager = launched.getIfAvailable(() -> load(environment, properties));
		if (properties.isAddMavenCentral())
			manager.addMavenCentral();

		manager.setLogLevel(properties.getLogLevel());
		manager.setRepositoryResolutionMode(properties.getResolutionMode());
		manager.setVerbosityMode(resolveVerbosityMode(environment, properties));
		properties.getRepositories().forEach(manager::addRepository);

		return manager;
	}

	// Started without YuiLauncher: Yui's libraries are loaded here, before the context needs them.
	private StandaloneLibraryManager load(Environment environment, AttacheProperties properties) {
		StandaloneLibraryManager manager = new StandaloneLibraryManager(
				new SpringLoggingHelper(),
				Paths.get(properties.getLibraryPath()),
				".",
				YuiApplication.class.getClassLoader(),
				resolveVerbosityMode(environment, properties)
		);

		if (properties.isAddMavenCentral())
			manager.addMavenCentral();

		properties.getRepositories().forEach(manager::addRepository);

		if (properties.isEnabled())
			manager.loadDescriptors();

		return manager;
	}

	private VerbosityMode resolveVerbosityMode(Environment environment, AttacheProperties properties) {
		return environment.getProperty("attache.verbosity-mode") == null
				? VerbosityMode.SUMMARY
				: properties.getVerbosityMode();
	}

	@Bean
	@Qualifier("version")
	public String version() {
		return System.getProperty("app.version") != null ? System.getProperty("app.version") : "0.0.1-SNAPSHOT";
	}

	@Bean
	@Qualifier("dataPath")
	public Path dataPath() {
		return dataFolder();
	}

	// Yui's data folder: app.dir, or the folder Yui is started in; made when it is missing.
	private static Path dataFolder() {
		String dir = System.getProperty("app.dir");

		if (dir == null || dir.isEmpty())
			dir = Paths.get(".").toAbsolutePath().normalize().toString();

		Path dataPath = Paths.get(dir);

		if (!Files.exists(dataPath)) {
			try {
				Files.createDirectories(dataPath);
			} catch (IOException e) {
				throw new IllegalStateException("Failed to create data directory: " + dataPath, e);
			}
		}

		return dataPath;
	}

	@Bean
	@Qualifier("stylesPath")
	public Path stylesPath(@Qualifier("dataPath") Path dataPath) {
		// Read only, like every config folder: without it, the style takes its defaults.
		return dataPath.resolve(Constants.Structure.stylesDir);
	}

	@Bean
	@Qualifier("messagesPath")
	public Path messagesPath(@Qualifier("dataPath") Path dataPath) {
		// Read only, like every config folder: without it, every text takes its default.
		return dataPath.resolve(Constants.Structure.messagesDir);
	}
}
