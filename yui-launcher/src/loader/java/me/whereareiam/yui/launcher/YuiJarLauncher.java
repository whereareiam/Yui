package me.whereareiam.yui.launcher;

import org.springframework.boot.loader.launch.JarLauncher;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.Collection;

/**
 * The {@code Main-Class} of {@code Yui.jar}: Spring Boot's launcher of the jar, with a class loader Attache can add
 * libraries to. Yui's start ({@code YuiLauncher}) has Attache load every library Yui needs into the loader its classes
 * come from; Spring Boot's own loader of a jar holding only nested jars finds classes in those jars alone and never in
 * what is added later, so Yui's classes are loaded by a plain {@link URLClassLoader} over the same jars instead.
 */
public final class YuiJarLauncher extends JarLauncher {
	private YuiJarLauncher() throws Exception {
	}

	/**
	 * Starts {@code Yui.jar}.
	 *
	 * @param args the program's arguments
	 * @throws Exception when the jar cannot be read or Yui fails to start
	 */
	public static void main(String[] args) throws Exception {
		new YuiJarLauncher().launch(args);
	}

	@Override
	protected ClassLoader createClassLoader(Collection<URL> urls) {
		return new URLClassLoader("yui", urls.toArray(URL[]::new), getClass().getClassLoader());
	}
}
