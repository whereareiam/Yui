package me.whereareiam.yui.api.persistence;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.type.DatabaseType;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Holds a module's migrations to Yui's rule: each version is written once, in {@code common/}, with Yui's
 * placeholders where the databases spell a type differently. Only the versions shipped before in a copy per database
 * stay in {@code h2/}, {@code postgresql/} and {@code mariadb/}, the same ones in each, since a database they made
 * keeps their checksums.
 *
 * <pre>{@code
 * @Test
 * void migrations_AreWrittenOnce() {
 *     MigrationLayout.check("db/migration/onboarding/", Set.of("1", "2"));
 * }
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MigrationLayout {
	private static final Pattern VERSION = Pattern.compile("V([0-9._]+)__.+\\.sql");

	/**
	 * @param folder the folder of the migrations on the test's class path, ending in {@code /}
	 * @param copied the versions shipped in a copy per database, none for a module that never had one
	 * @throws AssertionError when a folder of a database holds other versions, or a version is written twice
	 */
	public static void check(@NotNull String folder, @NotNull Set<String> copied) {
		for (DatabaseType database : DatabaseType.values()) {
			Set<String> versions = versions(folder + database.getScheme());
			if (!versions.equals(copied))
				throw new AssertionError(folder + database.getScheme() + " holds " + versions + " instead of the copies " + copied
						+ " shipped before; write a new migration once, in " + folder + "common");
		}

		Set<String> twice = new HashSet<>(versions(folder + "common"));
		twice.retainAll(copied);
		if (!twice.isEmpty()) throw new AssertionError(folder + "common holds " + twice + " again");
	}

	private static Set<String> versions(String folder) {
		URL found = MigrationLayout.class.getClassLoader().getResource(folder);
		if (found == null) return Set.of();

		try (Stream<Path> files = Files.list(Path.of(found.toURI()))) {
			return files.map(file -> VERSION.matcher(file.getFileName().toString()))
					.filter(Matcher::matches)
					.map(matcher -> matcher.group(1))
					.collect(Collectors.toSet());
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		} catch (URISyntaxException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
