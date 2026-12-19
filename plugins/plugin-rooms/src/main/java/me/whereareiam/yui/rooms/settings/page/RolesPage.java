package me.whereareiam.yui.rooms.settings.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The page of Settings that picks the roles whose holders may join, for a room limited to roles: any of the roles its
 * owner holds.
 */
@Order(3)
@Component
@RequiredArgsConstructor
public class RolesPage implements DialogPage<SettingsDraft> {
	private static final SettingsMessages.RolesPage MESSAGES = new GeneratedSettingsMessages().roles();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public boolean applies(@NotNull SettingsDraft draft) {
		return draft.getSetup().getAdmission() == Admission.ROLES;
	}

	@Override
	public @NotNull MessageEmbed show(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		boolean nothing = draft.getChoices().getRoles().isEmpty();
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(nothing ? MESSAGES.nothing() : MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		Set<Long> picked = draft.getSetup().getRoles();
		return draft.getChoices().getRoles().entrySet().stream()
				.map(role -> SelectOption.of(role.getValue(), String.valueOf(role.getKey())).withDefault(picked.contains(role.getKey())))
				.toList();
	}

	@Override
	public int most(@NotNull SettingsDraft draft) {
		return Math.max(1, draft.getChoices().getRoles().size());
	}

	@Override
	public void chosen(@NotNull SettingsDraft draft, @NotNull List<String> values) {
		Set<Long> roles = values.stream().map(Long::parseLong).collect(Collectors.toSet());
		draft.change(setup -> setup.clearRoles().roles(roles));
	}

	@Override
	public boolean complete(@NotNull SettingsDraft draft) {
		return !draft.getSetup().getRoles().isEmpty();
	}
}
