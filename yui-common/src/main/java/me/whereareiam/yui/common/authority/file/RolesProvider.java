package me.whereareiam.yui.common.authority.file;

import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.role.model.config.DeclaredRole;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads every file under {@code roles/}, in any folders, into the declared roles, highest first: by their
 * {@code order}, those without one last, then by file and place in it. A key taken in two files, or one that is no key,
 * stops Yui, naming the files. Without the folder Yui keeps no role.
 */
@Component
@DependsOn("atlasProvider")
public class RolesProvider extends DefaultConfigProvider<Roles> {
	@Autowired
	private ConfigReader reader;

	@Override
	protected @NotNull Roles load() {
		Map<String, DeclaredRole> read = new LinkedHashMap<>();
		reader.readFolder(folder().resolve("roles"), DeclaredRole.class, ConfigReader.Uniqueness.ACROSS_FILES).values()
				.forEach(read::putAll);

		Map<String, DeclaredRole> ordered = new LinkedHashMap<>();
		read.entrySet().stream()
				.sorted(Comparator.comparing(role -> role.getValue().getOrder(), Comparator.nullsLast(Comparator.naturalOrder())))
				.forEach(role -> ordered.put(role.getKey(), role.getValue()));

		return new Roles(ordered);
	}

	@Override
	public Class<Roles> getObjectType() {
		return Roles.class;
	}
}
