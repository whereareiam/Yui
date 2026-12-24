package me.whereareiam.yui.common.panel;

import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.action.RecordingActionService;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.persistence.core.InMemoryPanelPersistence;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.panel.config.PanelFiles;
import me.whereareiam.yui.common.panel.config.PanelSettings;
import me.whereareiam.yui.common.panel.config.PanelsProvider;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import me.whereareiam.yui.common.service.lifecycle.LifecycleOrchestrator;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Keeps a panel in a channel of {@code channels/} on the start that makes the channel, which has no id before.
 */
class PanelsTaskTest {
	private static final long MADE = 7L;

	private final MappedAtlas atlas = MappedAtlas.empty().with("information", DiscordKind.CHANNEL);
	private final InMemoryPanelPersistence persistence = new InMemoryPanelPersistence();
	private final PanelRenderer renderer = new PanelRenderer(new KeyTextService(), new PlainEmbeds(), new IdleInteractionService());
	// Yui sees no channel, so a panel is kept and never sent.
	private final DefaultPanelService panels = new DefaultPanelService(
			new PanelPublisher(new FixedHomeGuild(null), persistence, renderer), new RecordingActionService(), persistence,
			new PanelViews(renderer, Clock.systemUTC())
	);
	private final FilePanels files = new FilePanels(new OnePanel(), panels, persistence, atlas, new PlainEmbeds());

	@Test
	@SuppressWarnings("unchecked")
	void aPanel_IsKeptInAChannelMadeOnTheSameStart() {
		ObjectProvider<LifecycleTask> tasks = mock(ObjectProvider.class);
		when(tasks.orderedStream()).thenReturn(Stream.of(new PanelsTask(files), new MakesTheChannel()));

		new LifecycleOrchestrator(tasks, mock(ApplicationEventPublisher.class)).onStartup();

		assertEquals(List.of(MADE), panels.panels().stream().map(Panel::getChannel).toList());
	}

	private static final class OnePanel extends PanelsProvider {
		@Override
		protected @NotNull PanelFiles load() {
			PanelSettings settings = PanelSettings.builder().channel(ChannelRef.of("information")).build();

			return new PanelFiles(Map.of("server", Map.of("information", settings)));
		}
	}

	private final class MakesTheChannel implements LifecycleTask {
		@Override
		public @NotNull String getName() {
			return "AUTHORITY";
		}

		@Override
		public @NotNull CompletableFuture<Void> start() {
			atlas.with("information", DiscordKind.CHANNEL, MADE);

			return CompletableFuture.completedFuture(null);
		}
	}
}
