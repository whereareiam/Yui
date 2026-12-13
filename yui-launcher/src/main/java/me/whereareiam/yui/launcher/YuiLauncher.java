package me.whereareiam.yui.launcher;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.attache.common.logging.adapter.JDKLoggingHelper;
import me.whereareiam.attache.platform.standalone.StandaloneLibraryManager;
import me.whereareiam.yui.YuiApplication;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.logging.Logger;

/**
 * The start of {@code Yui.jar}, in the class loader {@code YuiJarLauncher} makes for it. The jar holds only Yui's
 * modules and Attache, so the launcher first has Attache load every other library Yui needs, Spring included, into that
 * loader, and only then starts {@link YuiApplication}, handing it the library manager that loaded them. It names no
 * library's type itself, since it runs before they are loaded.
 *
 * <p>Started with {@code --fetch-libraries}, it downloads Yui's libraries and those of every plugin in
 * {@code plugins/} and ends without starting Yui, so that an image of Yui holds everything its start needs.</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class YuiLauncher {
	private static final String FETCH_LIBRARIES = "--fetch-libraries";

	static void main(String[] args) throws IOException {
		StandaloneLibraryManager libraries = preloadRuntimeDependencies();
		if (List.of(args).contains(FETCH_LIBRARIES)) {
			YuiApplication.fetchPluginLibraries();
			return;
		}

		YuiApplication.run(args, libraries);
	}

	private static StandaloneLibraryManager preloadRuntimeDependencies() {
		LauncherAttacheConfiguration configuration = LauncherAttacheConfiguration.load(System.getProperties());
		StandaloneLibraryManager manager = new StandaloneLibraryManager(
				new JDKLoggingHelper(Logger.getLogger("Attache")),
				Paths.get(configuration.getLibraryPath()),
				".",
				YuiLauncher.class.getClassLoader(),
				configuration.getVerbosityMode()
		);
		manager.loadDescriptors();

		return manager;
	}
}
