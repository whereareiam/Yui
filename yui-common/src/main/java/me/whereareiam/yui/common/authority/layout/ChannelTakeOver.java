package me.whereareiam.yui.common.authority.layout;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.atlas.DefaultAtlas;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.managers.channel.attribute.IPermissionContainerManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Takes over an existing category or channel a key of {@code channels/} names with {@code id:}, an id or a name of
 * {@code atlas/}, instead of making one.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class ChannelTakeOver {
	private final @NotNull DefaultAtlas atlas;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull AuthorityAudit audit;

	/**
	 * Takes over the existing category or channel an item names, once: it is Yui's from now on, and where Yui keeps its
	 * access, its role overwrites give way to that access.
	 *
	 * @return the channel, empty when the item takes nothing over
	 * @throws IllegalStateException when its name stands for no channel of its kind, or several
	 */
	@NotNull Optional<GuildChannel> take(@NotNull Guild guild, @NotNull DeclaredLayout.Item item) {
		String text = item.getTakeOver();
		if (text == null) return Optional.empty();

		DiscordKind kind = item.isCategory() ? DiscordKind.CATEGORY : DiscordKind.CHANNEL;
		Set<Long> ids = atlas.fromFiles(kind, text);
		String path = "channels/: " + item.getKey().getName() + ".id: " + text;
		if (ids.size() != 1) throw new IllegalStateException(path + " stands for " + ids.size() + " " + kind.plural() + " where one goes");

		GuildChannel channel = guild.getGuildChannelById(ids.iterator().next());
		if (channel == null || channel.getType() != ChannelLayout.type(item.getType()))
			throw new IllegalStateException(path + " is no " + (item.isCategory() ? "category" : item.getType()) + " of the server");

		persistence.madeChannel(item.getKey().stored(), channel.getIdLong());
		if (item.getAccess() != null && channel instanceof IPermissionContainer container) clearRoles(container);
		audit.taken(channel, item.getKey().getName());
		log.info("[Authority] Took over {} for {}", channel.getName(), item.getKey().getName());

		return Optional.of(channel);
	}

	// Every role overwrite but @everyone's: the channel's access decides from now on.
	private static void clearRoles(IPermissionContainer container) {
		List<PermissionOverride> roles = container.getRolePermissionOverrides().stream()
				.filter(override -> override.getIdLong() != container.getGuild().getIdLong())
				.toList();
		if (roles.isEmpty()) return;

		IPermissionContainerManager<?, ?> manager = container.getManager();
		roles.forEach(override -> manager.removePermissionOverride(override.getIdLong()));
		manager.reason("Taken over for channels/: its access decides").complete();
	}
}
