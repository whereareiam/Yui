package me.whereareiam.yui.assistant.chat.answer;

import me.whereareiam.parley.Parley;
import me.whereareiam.parley.feature.standing.StandingStore;
import me.whereareiam.parley.feature.standing.model.Regard;
import me.whereareiam.parley.feature.standing.points.PointsStanding;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.testing.MemoryTranscript;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.assistant.agent.AgentParts;
import me.whereareiam.yui.assistant.agent.ParleyMapping;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.AlertEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.BandEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.StandingEntry;
import me.whereareiam.yui.assistant.chat.ChatMessages;
import me.whereareiam.yui.assistant.chat.StaffPick;
import me.whereareiam.yui.assistant.chat.StandingAlerts;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Yui calls for help once a member's standing falls into the alert's band, and again only after it climbed out.
 */
class StandingWatchTest {
	private static final long ANN = 2L;

	private final RecordingAuditService audit = new RecordingAuditService();
	private final StandingAlerts alerts = new StandingAlerts(new StaffPick(), MappedAtlas.empty(), new KeyTextService(),
			new PlainEmbeds(), audit);
	private final Regards store = new Regards();
	private final RunningAgent agent = agent();
	private final Speaker ann = new Speaker(String.valueOf(ANN), "Ann");

	@Test
	void fallingIntoTheBand_CallsForHelpOnce() {
		answer(-10);
		answer(-5);

		assertEquals(1, audit.recorded().size());
	}

	@Test
	void climbingOutAndFallingAgain_CallsAgain() {
		answer(-10);
		answer(10);
		answer(-10);

		assertEquals(2, audit.recorded().size());
	}

	@Test
	void anotherBand_CallsNobody() {
		answer(-3);

		assertEquals(List.of(), audit.recorded());
	}

	// One answer that moves Ann's points by the delta.
	private void answer(int delta) {
		Message message = message();
		StandingWatch watch = Objects.requireNonNull(StandingWatch.of(agent, message, alerts));
		Objects.requireNonNull(agent.getStanding()).adjust(ann, delta);
		watch.answered();
	}

	private RunningAgent agent() {
		StandingEntry standing = new StandingEntry();
		standing.setJudge("jev");
		standing.setLowest(-20);
		standing.setHighest(20);
		standing.setMaxDelta(10);
		standing.setBands(List.of(band("angry", -6), band("calm", 20)));
		AlertEntry alert = new AlertEntry();
		alert.setBand("angry");
		standing.setAlert(alert);
		AgentEntry entry = new AgentEntry();
		entry.setStanding(standing);

		Parley parley = Parley.of(new ParleySettings(List.of(), List.of(), List.of(), HealthSettings.defaults()), List.of(),
				Clock.systemUTC());
		AgentParts parts = new AgentParts(parley, AgentSettings.builder().name("chatty").chain("c").instructions("").build(),
				new MemoryTranscript(), List.of());

		return new RunningAgent("chatty", entry, parts, null, new PointsStanding(ParleyMapping.points(standing), store, Clock.systemUTC()),
				ChatMessages.triggers(heard -> false), null, List.of());
	}

	private static BandEntry band(String name, int upTo) {
		BandEntry band = new BandEntry();
		band.setName(name);
		band.setUpTo(upTo);

		return band;
	}

	private static Message message() {
		MessageChannelUnion channel = ChatMessages.text("100");
		MessageCreateAction sent = mock(MessageCreateAction.class);
		when(channel.sendMessage(anyString())).thenReturn(sent);
		when(sent.setAllowedMentions(anyCollection())).thenReturn(sent);
		when(sent.mentionRoles(anyCollection())).thenReturn(sent);
		when(channel.getAsMention()).thenReturn("<#100>");
		Message message = ChatMessages.message(10L, channel, ANN, "you are useless", false);
		when(message.getJumpUrl()).thenReturn("https://discord.com/m/10");

		return message;
	}

	// Members' regards in memory.
	private static final class Regards implements StandingStore {
		private final Map<String, Regard> regards = new HashMap<>();

		@Override
		public @NotNull Optional<Regard> regard(@NotNull String speakerId) {
			return Optional.ofNullable(regards.get(speakerId));
		}

		@Override
		public void save(@NotNull String speakerId, @NotNull Regard regard) {
			regards.put(speakerId, regard);
		}
	}
}
