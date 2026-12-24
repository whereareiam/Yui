package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.AccessRequirements;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.common.authority.file.ChannelsProvider;
import me.whereareiam.yui.common.authority.layout.DeclaredLayout;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Who sees a channel or category, as entries: those {@code channels/} declares, read from the files, so they are there
 * before Authority keeps the channel at startup; or, where its permissions are left to Discord, what Discord says.
 */
@Component
@RequiredArgsConstructor
class ChannelEntries {
	private static final Set<Permission> SEEING = Set.of(Permission.VIEW_CHANNEL);

	private final @NotNull ChannelsProvider channels;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull HomeGuild home;

	/**
	 * @return the entries, none when nobody but Yui sees the channel or the server has none of that id
	 */
	@NotNull List<AccessEntry> of(long channel) {
		return declared(channel).orElseGet(() -> ofDiscord(channel));
	}

	private Optional<List<AccessEntry>> declared(long channel) {
		Map<String, Long> made = persistence.madeChannels();

		return DeclaredLayout.of(channels.get()).getItems().stream()
				.filter(item -> Objects.equals(made.get(item.getKey().stored()), channel))
				.findFirst()
				.map(DeclaredLayout.Item::getAccess);
	}

	private List<AccessEntry> ofDiscord(long id) {
		Guild guild = home.guild();
		GuildChannel channel = guild == null ? null : guild.getGuildChannelById(id);
		if (!(channel instanceof IPermissionContainer container)) return List.of();

		List<AccessEntry> entries = new ArrayList<>();
		boolean everyone = guild.getPublicRole().hasPermission(channel, SEEING);
		if (everyone) entries.add(seeing(Requirements.none()));
		else guild.getRoles().stream()
				.filter(role -> !role.isPublicRole() && role.hasPermission(channel, SEEING))
				.map(role -> seeing(AccessRequirements.of("role", List.of(role.getId()))))
				.forEach(entries::add);
		container.getPermissionOverrides().stream().flatMap(override -> ofOverwrite(override, everyone).stream()).forEach(entries::add);

		return List.copyOf(entries);
	}

	// A member's own overwrite, and one that keeps a role out where everyone else sees the channel.
	private static Optional<AccessEntry> ofOverwrite(PermissionOverride override, boolean everyone) {
		Role role = override.getRole();
		if (override.isRoleOverride() && (role == null || role.isPublicRole() || !everyone)) return Optional.empty();

		Requirements requires = AccessRequirements.of(override.isRoleOverride() ? "role" : "user", List.of(override.getId()));
		if (override.getDenied().containsAll(SEEING)) return Optional.of(new AccessEntry(null, requires, null, SEEING));
		if (!override.isRoleOverride() && override.getAllowed().containsAll(SEEING)) return Optional.of(seeing(requires));

		return Optional.empty();
	}

	private static AccessEntry seeing(Requirements requires) {
		return new AccessEntry(null, requires, SEEING, null);
	}
}
