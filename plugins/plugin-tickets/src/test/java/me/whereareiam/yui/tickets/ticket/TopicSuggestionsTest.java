package me.whereareiam.yui.tickets.ticket;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.type.interaction.CategoriesCondition;
import me.whereareiam.yui.common.permission.type.interaction.ChannelsCondition;
import me.whereareiam.yui.tickets.model.Topic;
import me.whereareiam.yui.tickets.model.Topics;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.Interaction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * The suggested topic is the first in the file whose {@code suggest} holds where the member asks; a topic without one is
 * never suggested.
 */
class TopicSuggestionsTest {
	private static final long SOCIALISMUS = 50L;
	private static final long IDENTICA = 60L;
	private static final long BETA = 61L;

	private final MappedAtlas atlas = MappedAtlas.empty()
			.with("socialismus", DiscordKind.CATEGORY, SOCIALISMUS)
			.with("identica", DiscordKind.CATEGORY, IDENTICA);
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> atlas);
	private final Conditions conditions = new PermissionConfiguration().conditions(configura,
			List.of(new CategoriesCondition(atlas), new ChannelsCondition(atlas)));

	@Test
	void theFirstTopicThatHolds_IsSuggested() throws IOException {
		TopicSuggestions suggestions = suggestions("""
				general: {}
				socialismus:
				  suggest:
				    - categories: [socialismus]
				identica:
				  suggest:
				    - any:
				        - categories: [identica]
				        - channels: ["61"]
				""");

		assertEquals(Optional.of("socialismus"), suggestions.suggest(in(SOCIALISMUS, 1L)).join());
		assertEquals(Optional.of("identica"), suggestions.suggest(in(IDENTICA, 2L)).join());
		assertEquals(Optional.of("identica"), suggestions.suggest(in(0L, BETA)).join());
		assertEquals(Optional.empty(), suggestions.suggest(in(70L, 3L)).join());
	}

	private TopicSuggestions suggestions(String yaml) throws IOException {
		Map<String, Topic> read = new LinkedHashMap<>();
		Map<?, ?> raw = configura.mapper().readValue(yaml, Map.class);
		for (Object id : raw.keySet())
			read.put(id.toString(), configura.mapper().convertValue(raw.get(id), Topic.class));

		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("topics", new Topics(read));

		InMemoryFluctlightService members = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		RequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(null), members);

		return new TopicSuggestions(conditions, checks, beans.getBeanProvider(Topics.class));
	}

	private static Interaction in(long category, long channel) {
		TextChannel text = mock(TextChannel.class, withSettings().extraInterfaces(MessageChannelUnion.class));
		when(text.getParentCategoryIdLong()).thenReturn(category);
		when(text.getIdLong()).thenReturn(channel);
		Interaction interaction = mock(Interaction.class);
		when(interaction.getUser()).thenReturn(mock(User.class));
		when(interaction.getGuildChannel()).thenReturn(text);
		when(interaction.getChannel()).thenReturn((MessageChannelUnion) text);

		return interaction;
	}
}
