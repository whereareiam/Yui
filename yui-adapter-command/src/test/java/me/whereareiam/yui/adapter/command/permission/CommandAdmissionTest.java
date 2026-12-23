package me.whereareiam.yui.adapter.command.permission;

import com.fasterxml.jackson.core.JsonProcessingException;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.definition.ProvidedDefinition;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.CooldownActiveException;
import me.whereareiam.yui.api.command.exception.RequirementFailedException;
import me.whereareiam.yui.api.command.model.CommandCooldown;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.limit.DefaultLimits;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.member.PermissionCondition;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.incendo.cloud.Command;
import org.incendo.cloud.meta.CommandMeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.threeten.extra.MutableClock;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A use of a command runs once its {@code requires:} hold for who used it, and only such a use starts the cooldown.
 */
class CommandAdmissionTest {
	private static final long MEMBER = 42L;

	private final MutableClock clock = MutableClock.of(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private final StaticListableBeanFactory beans = new StaticListableBeanFactory();
	private Guild guild;
	private User user;
	private CommandAdmission admission;
	private Command<Interaction> clear;

	@BeforeEach
	void setUp() throws JsonProcessingException {
		guild = mock(Guild.class);
		user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);

		CommandDefinitionRegistry definitions = new CommandDefinitionRegistry();
		CommandDefinition definition = CommandDefinition.builder()
				.requires(configura.mapper().readValue("- permission: MANAGE_SERVER", Requirements.class))
				.cooldown(new CommandCooldown(true, Duration.ofSeconds(10), null))
				.build();
		definitions.put("clear", new ProvidedDefinition("yui", Source.INTERNAL, definition));

		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(), List.of(new PermissionCondition()));
		CommandPlaces places = new CommandPlaces(conditions, definitions);
		DefaultRequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(guild),
				new InMemoryFluctlightService(DiscordLocale.ENGLISH_US));
		DefaultLimits limits = new DefaultLimits(beans.getBeanProvider(LimitPersistence.class), clock);
		admission = new CommandAdmission(definitions, places, checks, new CommandCooldowns(limits, clock));

		clear = Command.<Interaction>newBuilder("clear", CommandMeta.builder().with(YuiCommandMetaKeys.DEFINITION, "clear").build())
				.build();
	}

	@Test
	void aMemberTheRequirementsStop_IsRefusedAndStartsNoCooldown() {
		CompletionException refused = assertThrows(CompletionException.class, () -> admission.admit(clear, used()).join());
		assertInstanceOf(RequirementFailedException.class, refused.getCause());

		assertDoesNotThrow(() -> admission.admit(clear, used(Permission.MANAGE_SERVER)).join());
	}

	@Test
	void aUseThatMayRun_StartsTheCooldown() {
		admission.admit(clear, used(Permission.MANAGE_SERVER)).join();

		Interaction again = used(Permission.MANAGE_SERVER);
		CompletionException held = assertThrows(CompletionException.class, () -> admission.admit(clear, again).join());
		assertInstanceOf(CooldownActiveException.class, held.getCause());
	}

	// A use of the command by the member, in Yui's guild, holding the given permissions.
	private Interaction used(Permission... permissions) {
		Member member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		Set<Permission> held = Set.of(permissions);
		when(member.hasPermission(anyCollection())).thenAnswer(call -> held.containsAll(call.<Collection<Permission>>getArgument(0)));

		GenericCommandInteractionEvent event = mock(GenericCommandInteractionEvent.class);
		when(event.getUser()).thenReturn(user);
		when(event.getMember()).thenReturn(member);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new Interaction(fluctlight, guild, event, null, List.of());
	}
}
