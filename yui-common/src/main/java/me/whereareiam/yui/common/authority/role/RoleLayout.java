package me.whereareiam.yui.common.authority.role;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.role.model.config.DeclaredRole;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.common.authority.layout.AuthorityAudit;
import me.whereareiam.yui.common.authority.layout.OrderSlots;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.managers.RoleManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Makes Discord's roles what {@code roles/} declares: makes each missing role, or takes over the one its {@code id:}
 * names, keeps what is written of its name, colour, whether it is shown apart and mentionable, and its permissions, and
 * puts the roles with an order in it, in the places they hold. What is not written stays as it is in Discord. A role at
 * or above Yui's own is left as it is, since Discord lets Yui change none of it, and none is ever raised above it. Roles
 * Yui did not make or take over are never touched; what it kept that left the files is found, for an operator to confirm
 * deleting. Runs on Authority's thread.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleLayout {
	private final @NotNull HomeGuild home;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull TextService texts;
	private final @NotNull AuthorityAudit audit;
	private final @NotNull RoleTakeOver takeOver;

	/**
	 * Brings Discord in line with the declared roles.
	 *
	 * @return the Discord id of every declared role, by key
	 */
	public @NotNull Map<String, Long> apply(@NotNull Roles declared) {
		Guild guild = home.guild();
		if (guild == null) return Map.of();

		Member self = guild.getSelfMember();
		Map<String, Long> made = persistence.madeRoles();
		Map<String, Long> ids = new LinkedHashMap<>();
		List<Role> ordered = new ArrayList<>();
		declared.all().forEach((key, role) -> {
			Optional<Role> existing = Optional.ofNullable(made.get(key)).map(guild::getRoleById)
					.or(() -> takeOver.take(guild, key, role.getId()));
			Role found = existing.orElseGet(() -> create(guild, self, key, role));
			ids.put(key, found.getIdLong());
			if (!self.canInteract(found)) {
				log.warn("[Authority] The role {} of {} stands at or above Yui's own; Yui leaves it as it is", found.getName(), key);
				return;
			}

			if (existing.isPresent()) keep(self, key, role, found);
			if (role.getOrder() != null) ordered.add(found);
		});

		OrderSlots.sort(guild.modifyRolePositions(false), ordered);

		return ids;
	}

	/**
	 * Finds what Yui kept that left the files; what is already gone from Discord is forgotten.
	 *
	 * @return the leftovers, which wait for an operator
	 */
	public @NotNull List<Leftover> leftovers(@NotNull Roles declared) {
		Guild guild = home.guild();
		if (guild == null) return List.of();

		List<Leftover> leftovers = new ArrayList<>();
		persistence.madeRoles().forEach((key, id) -> {
			if (declared.all().containsKey(key)) return;

			Role role = guild.getRoleById(id);
			if (role == null) persistence.forgetRole(key);
			else leftovers.add(new Leftover(key, id, role.getName()));
		});

		return leftovers;
	}

	/**
	 * Deletes a role Yui kept, as an operator confirmed.
	 */
	public void delete(@NotNull Leftover leftover, @NotNull String confirmer) {
		Guild guild = home.guild();
		Role role = guild == null ? null : guild.getRoleById(leftover.getRole());
		if (role != null) role.delete().reason("Left roles/; " + confirmer + " confirmed").complete();

		persistence.forgetRole(leftover.getKey());
		audit.roleDeleted(leftover.getName(), confirmer);
		log.info("[Authority] Deleted the role {}, as {} confirmed", leftover.getName(), confirmer);
	}

	/**
	 * Leaves a role an operator declined deleting as it is, and stops keeping it.
	 */
	public void letGo(@NotNull Leftover leftover) {
		persistence.forgetRole(leftover.getKey());
		log.info("[Authority] Let go of the role {}: it stays as it is", leftover.getName());
	}

	// A new role, which Discord puts at the bottom, below Yui's own.
	private Role create(Guild guild, Member self, String key, DeclaredRole declared) {
		Role role = guild.createRole()
				.setName(name(key).orElse(key))
				.setColor(color(key, declared).orElse(null))
				.setHoisted(Boolean.TRUE.equals(declared.getHoist()))
				.setMentionable(Boolean.TRUE.equals(declared.getMentionable()))
				.setPermissions(permissions(self, key, declared).orElseGet(() -> EnumSet.noneOf(Permission.class)))
				.reason("Declared in roles/ as " + key)
				.complete();
		persistence.madeRole(key, role.getIdLong());
		audit.roleCreated(role, key);
		log.info("[Authority] Made the role {} for {}", role.getName(), key);

		return role;
	}

	// What is written of its name, colour, hoist, mentionable and permissions, changed only where it differs.
	private void keep(Member self, String key, DeclaredRole declared, Role role) {
		List<Consumer<RoleManager>> changes = new ArrayList<>();
		name(key).filter(name -> !name.equals(role.getName()))
				.ifPresent(name -> changes.add(manager -> manager.setName(name)));
		color(key, declared).filter(color -> color != role.getColorRaw())
				.ifPresent(color -> changes.add(manager -> manager.setColor(color)));
		Optional.ofNullable(declared.getHoist()).filter(hoist -> hoist != role.isHoisted())
				.ifPresent(hoist -> changes.add(manager -> manager.setHoisted(hoist)));
		Optional.ofNullable(declared.getMentionable()).filter(mentionable -> mentionable != role.isMentionable())
				.ifPresent(mentionable -> changes.add(manager -> manager.setMentionable(mentionable)));

		permissions(self, key, declared).filter(permissions -> !permissions.equals(role.getPermissions()))
				.ifPresent(permissions -> changes.add(manager -> manager.setPermissions(permissions)));
		if (changes.isEmpty()) return;

		RoleManager manager = role.getManager();
		changes.forEach(change -> change.accept(manager));
		manager.reason("Kept as roles/ declares " + key).complete();
	}

	// A text of messages/<locale>/roles.yml, in Yui's own language: Discord shows one name to everyone.
	private Optional<String> name(String key) {
		Message name = Message.of("roles." + key + ".name");

		return texts.has(name) ? Optional.of(texts.resolve(name, settings.getObject().getLocale())) : Optional.empty();
	}

	private static Optional<Integer> color(String key, DeclaredRole declared) {
		String color = declared.getColor();
		if (color == null || color.isBlank()) return Optional.empty();

		String hex = color.strip().startsWith("#") ? color.strip().substring(1) : color.strip();
		if (!hex.matches("[0-9a-fA-F]{6}"))
			throw new IllegalStateException("roles/: " + key + ".color is no colour like #e67e22: " + color);

		return Optional.of(Integer.parseInt(hex, 16));
	}

	// Discord lets Yui give a role only permissions Yui has itself.
	private static Optional<EnumSet<Permission>> permissions(Member self, String key, DeclaredRole declared) {
		if (declared.getPermissions() == null) return Optional.empty();

		EnumSet<Permission> permissions = EnumSet.noneOf(Permission.class);
		permissions.addAll(declared.getPermissions());
		if (!self.hasPermission(permissions))
			throw new IllegalStateException("roles/: " + key + ".permissions gives what Yui itself may not: " + permissions);

		return Optional.of(permissions);
	}

	/**
	 * A role Yui kept that is no longer in {@code roles/}.
	 */
	@Value
	public static class Leftover {
		/**
		 * Its key, as it was in the files.
		 */
		@NotNull String key;

		/**
		 * The role, by id.
		 */
		long role;

		/**
		 * Its name.
		 */
		@NotNull String name;
	}
}
