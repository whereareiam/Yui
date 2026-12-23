package me.whereareiam.yui.adapter.command;

import com.fasterxml.jackson.core.JsonProcessingException;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.definition.ProvidedDefinition;
import me.whereareiam.yui.adapter.command.permission.CommandPlaces;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.command.model.ListedCommand;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.CommandCategory;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.location.ChannelsCondition;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The commands members are shown, under what they type, and whether a message's author may use one there.
 */
class CommandListingTest {
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private final CommandDefinitionRegistry definitions = new CommandDefinitionRegistry();
	private final Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(),
			List.of(new ChannelsCondition(MappedAtlas.empty())));
	private final CommandListing listing = new CommandListing(definitions, new CommandPlaces(conditions, definitions),
			new DefaultRequirementChecks(new FixedHomeGuild(null), new InMemoryFluctlightService(DiscordLocale.ENGLISH_US)));

	@Test
	void theCommandsShown_StandUnderWhatAMemberTypes() {
		put("main", command("yui", "{alias}").category(CommandCategory.NONE));
		put("reload", command("reload", "{command} {alias}"));
		put("ticket", command("ticket", "{alias}"));

		assertEquals(List.of("ticket", "yui reload"), paths());
	}

	@Test
	void aCommandThatIsOffOrHidden_IsNotShown() {
		put("off", command("off", "{alias}").enabled(false));
		put("hidden", command("hidden", "{alias}").hide(true));

		assertEquals(List.of(), paths());
	}

	@Test
	void withoutTheRootCommand_ACommandStandsOnItsOwn() {
		put("main", command("yui", "{alias}").enabled(false));
		put("reload", command("reload", "{command} {alias}"));

		assertEquals(List.of("reload"), paths());
	}

	@Test
	void anAuthor_MayUseACommandWhereItsRequirementsHold() throws JsonProcessingException {
		put("ticket", command("ticket", "{alias}")
				.requires(configura.mapper().readValue("[ { channels: [\"100\"] } ]", Requirements.class)));

		assertTrue(listing.mayUse("ticket", message("100")).join());
		assertFalse(listing.mayUse("ticket", message("200")).join());
		assertFalse(listing.mayUse("unknown", message("100")).join());
	}

	private List<String> paths() {
		return listing.listed().stream().map(ListedCommand::getPath).toList();
	}

	private void put(String id, CommandDefinition.CommandDefinitionBuilder definition) {
		definitions.put(id, new ProvidedDefinition("internal", Source.INTERNAL, definition.build()));
	}

	private static CommandDefinition.CommandDefinitionBuilder command(String alias, String usage) {
		return CommandDefinition.builder().enabled(true).alias(alias).usage(usage).category(CommandCategory.UTILITY);
	}

	private static Message message(String channel) {
		MessageChannelUnion place = mock(MessageChannelUnion.class);
		when(place.getId()).thenReturn(channel);
		when(place.getIdLong()).thenReturn(Long.parseLong(channel));
		User author = mock(User.class);
		when(author.getIdLong()).thenReturn(42L);
		Message message = mock(Message.class);
		when(message.getChannel()).thenReturn(place);
		when(message.getAuthor()).thenReturn(author);

		return message;
	}
}
