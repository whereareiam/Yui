package me.whereareiam.yui.launcher;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.attache.common.logging.adapter.JDKLoggingHelper;
import me.whereareiam.attache.platform.standalone.StandaloneLibraryManager;
import me.whereareiam.yui.YuiApplication;

import java.nio.file.Paths;
import java.util.logging.Logger;

/**
 * The entry point of {@code Yui.jar}. The jar holds only Yui's modules and Attache, so the launcher first has Attache
 * load every other library Yui needs, Spring included, and only then starts {@link YuiApplication}, handing it the
 * library manager that loaded them.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class YuiLauncher {
	static void main(String[] args) {
		StandaloneLibraryManager libraries = preloadRuntimeDependencies();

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
