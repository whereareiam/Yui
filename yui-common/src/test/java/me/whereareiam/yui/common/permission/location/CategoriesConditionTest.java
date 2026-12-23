package me.whereareiam.yui.common.permission.location;

import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.permission.Location;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.unions.IThreadContainerUnion;
import net.dv8tion.jda.api.interactions.Interaction;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * {@code categories:} holds in a channel of a listed category, and in a thread of such a channel.
 */
class CategoriesConditionTest {
	private static final long SOCIALISMUS = 50L;

	private final MappedAtlas atlas = MappedAtlas.empty().with("socialismus", DiscordKind.CATEGORY, SOCIALISMUS);
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> atlas);
	private final CategoriesCondition condition = new CategoriesCondition(atlas);

	@Test
	void holdsInAChannelOfAListedCategory() throws IOException {
		assertTrue(condition.holds(in(channel(SOCIALISMUS)), settings()).passed());
		assertFalse(condition.holds(in(channel(51L)), settings()).passed());
		assertFalse(condition.holds(in(channel(0L)), settings()).passed());
	}

	@Test
	void holdsInAThreadOfAChannelOfAListedCategory() throws IOException {
		ThreadChannel thread = mock(ThreadChannel.class);
		IThreadContainerUnion parent = mock(IThreadContainerUnion.class, withSettings()
				.extraInterfaces(TextChannel.class));
		when(((TextChannel) parent).getParentCategoryIdLong()).thenReturn(SOCIALISMUS);
		when(thread.getParentChannel()).thenReturn(parent);

		assertTrue(condition.holds(in(thread), settings()).passed());
	}

	private CategoriesCondition.Settings settings() throws IOException {
		return configura.mapper().readValue("categories: [socialismus]", CategoriesCondition.Settings.class);
	}

	private static TextChannel channel(long category) {
		TextChannel channel = mock(TextChannel.class);
		when(channel.getParentCategoryIdLong()).thenReturn(category);
		return channel;
	}

	private static Location in(GuildChannel channel) {
		Interaction interaction = mock(Interaction.class);
		when(interaction.getChannel()).thenReturn(channel);
		return Location.of(interaction);
	}
}
