package me.whereareiam.yui.assistant.behaviour;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.chat.ChatMessages;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.location.ChannelsCondition;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An agent's triggers know where the message was written, so {@code channels:} works in them as in a command's
 * requirements.
 */
class AgentConditionsTest {
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private final Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(),
			List.of(new ChannelsCondition(MappedAtlas.empty())));
	private final DefaultRequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(null),
			new InMemoryFluctlightService(DiscordLocale.ENGLISH_US));

	@ParameterizedTest
	@EnumSource(AgentMode.class)
	void anAgentsTriggers_HoldInTheChannelsTheyName(AgentMode mode) throws IOException {
		AgentEntry entry = new AgentEntry();
		entry.setMode(mode);
		entry.setTriggers(configura.mapper().readValue("[ { channels: [\"100\"] } ]", Requirements.class));

		AgentConditions agents = new AgentConditions(conditions, new ConfiguraReader(configura));
		DeferredPlace triggers = agents.triggers("agent", entry);

		assertTrue(holds(triggers, "100"));
		assertFalse(holds(triggers, "200"));
	}

	private boolean holds(DeferredPlace triggers, String channel) {
		Message message = ChatMessages.message(10L, ChatMessages.text(channel), 2L, "hello", false);
		Heard heard = new Heard("hello", false, false, null);

		return checks.check(triggers, message, situation -> situation.and(TriggerParts.HEARD, heard)).join().passed();
	}
}
