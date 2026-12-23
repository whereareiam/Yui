package me.whereareiam.yui.onboarding.journey.step;

import me.whereareiam.yui.api.component.PlainLanguagePicker;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.OnboardingState;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which languages the first step offers, and whether a member may go on without picking one.
 */
class WelcomeStepTest {
	private static final long MARA = 7L;
	private static final List<DiscordLocale> OFFERED = List.of(DiscordLocale.ENGLISH_US, DiscordLocale.GERMAN);

	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final MessageChannel channel = mock(MessageChannel.class);
	private final MessageCreateAction message = mock(MessageCreateAction.class);
	private final User mara = mock(User.class);
	private WelcomeStep step;

	@BeforeEach
	void setUp() {
		when(mara.getIdLong()).thenReturn(MARA);
		when(mara.getAsMention()).thenReturn("@Mara");
		when(channel.sendMessageEmbeds(any(MessageEmbed.class))).thenReturn(message);
		when(message.setComponents(anyCollection())).thenReturn(message);

		PlainLanguagePicker picker = new PlainLanguagePicker(OFFERED);
		KeyTextService texts = new KeyTextService();
		LanguageButtons buttons = new LanguageButtons(new IdleInteractionService(), picker, texts);
		step = new WelcomeStep(fluctlights, picker, buttons, new NativeNames(), texts, new PlainEmbeds());
	}

	@Test
	void aNewMember_PicksFromEveryLanguage_BeforeTheyMayGoOn() {
		fluctlights.get(mara);

		assertEquals(List.of("en-US", "de"), languages(enter()));
		assertTrue(description().contains("description"), description());
	}

	@Test
	void aMemberWhoChoseTheirLanguageInAnotherServer_MayGoOnAtOnce_OrPickAnother() {
		fluctlights.changePrimaryLanguage(fluctlights.get(mara), DiscordLocale.GERMAN);

		List<Button> buttons = enter();

		assertEquals(List.of("en-US"), languages(buttons.subList(0, 1)));
		assertEquals(2, buttons.size());
		assertTrue(description().contains("known"), description());
	}

	private static List<String> languages(List<Button> buttons) {
		return buttons.stream().map(Button::getLabel).toList();
	}

	private List<Button> enter() {
		step.onEnter(context());

		ArgumentCaptor<Collection<ActionRow>> rows = ArgumentCaptor.captor();
		verify(message).setComponents(rows.capture());

		return rows.getValue().stream().flatMap(row -> row.getButtons().stream()).toList();
	}

	private String description() {
		ArgumentCaptor<MessageEmbed> embed = ArgumentCaptor.captor();
		verify(channel).sendMessageEmbeds(embed.capture());

		return embed.getValue().getDescription();
	}

	private JourneyStepContext<OnboardingState> context() {
		Conversation conversation = new InMemoryConversationService(channel)
				.open(OnboardingJourneys.ID, Map.of(MARA, ConversationPart.MEMBER), ConversationOptions.none())
				.join();
		OnboardingState state = new OnboardingState(MARA, conversation, null, Set.of());
		var request = JourneySessionRequest.builder(OnboardingJourneys.ID, MARA, OnboardingState.class, state).build();

		return new JourneyStepContext<>(JourneySession.start("s1", request, "in-memory"), null);
	}

	private static final class NativeNames implements LanguageNames {
		@Override
		public @NotNull String name(@NotNull DiscordLocale language, @NotNull Fluctlight reader) {
			return name(language);
		}

		@Override
		public @NotNull String name(@NotNull DiscordLocale language) {
			return language.getNativeName();
		}

		@Override
		public @NotNull Optional<Emoji> emoji(@NotNull DiscordLocale language) {
			return Optional.empty();
		}
	}
}
