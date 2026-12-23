package me.whereareiam.yui.assistant.chat.answer;

import me.whereareiam.parley.Parley;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.answer.Usage;
import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.judge.JudgeSettings;
import me.whereareiam.parley.model.provider.ChainSettings;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.model.provider.ModelReference;
import me.whereareiam.parley.model.provider.ProviderSettings;
import me.whereareiam.parley.testing.MemoryTranscript;
import me.whereareiam.parley.testing.ScriptedModel;
import me.whereareiam.parley.testing.ScriptedProtocol;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.command.FixedCommandService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.assistant.agent.AgentParts;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.agent.model.config.MessageJudgeEntry;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.AgentLimits;
import me.whereareiam.yui.assistant.chat.ChatMessages;
import me.whereareiam.yui.assistant.chat.StaffButtons;
import me.whereareiam.yui.assistant.chat.StaffPick;
import me.whereareiam.yui.assistant.chat.StandingAlerts;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.assistant.type.Attention;
import me.whereareiam.yui.common.limit.DefaultLimits;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.channel.unions.GuildMessageChannelUnion;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.entities.sticker.GuildSticker;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class ReplierTest {
	private static final long ANN = 2L;

	private final ScriptedProtocol scripted = new ScriptedProtocol();
	private final ScriptedModel answers = scripted.model("main", "answer");
	private final ScriptedModel judge = scripted.model("judging", "judge");
	private static final ChatScope GENERAL = ChatScope.channel("100");

	private final MessageChannelUnion general = ChatMessages.text("100");

	private MutableClock clock;
	private ManualScheduler scheduler;
	private InMemoryFluctlightService fluctlights;
	private FixedCommandService commands;
	private RunningAgent agent;
	private Replier replier;

	@BeforeEach
	void setUp() {
		clock = MutableClock.of(Instant.parse("2026-12-13T12:00:00Z"), ZoneOffset.UTC);
		fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		RequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(null), fluctlights);
		DefaultLimits limits = new DefaultLimits(new StaticListableBeanFactory().getBeanProvider(LimitPersistence.class), clock);
		StandingAlerts alerts = new StandingAlerts(new StaffPick(), MappedAtlas.empty(), new KeyTextService(), new PlainEmbeds(),
				new RecordingAuditService());
		commands = new FixedCommandService().with("migrate", true);
		MessageFeatures features = new MessageFeatures(fluctlights, checks, new PluginCollection<>(AssistantTool.class), alerts,
				commands, new KeyTextService());
		StaffButtons staff = new StaffButtons(new IdleInteractionService(), new KeyTextService(), MappedAtlas.empty());

		agent = agent();
		scheduler = new ManualScheduler(clock);
		AgentLimits daily = new AgentLimits(limits, clock);
		MessageJudging judging = new MessageJudging(daily, commands, new KeyTextService());
		replier = new Replier(scheduler, new KeyTextService(), daily, judging, features, staff);
	}

	@Test
	void aShortAnswer_IsOneMessage() {
		assertEquals(List.of("Hello Ann"), Replier.parts("Hello Ann"));
	}

	@Test
	void aLongAnswer_IsSplitAtALineBreakIntoMessagesDiscordTakes() {
		String first = "a".repeat(1500);
		String second = "b".repeat(1500);

		List<String> parts = Replier.parts(first + "\n" + second);

		assertEquals(List.of(first, second), parts);
	}

	@Test
	void anAnswerWithoutLineBreaks_IsCutAtTheLongestMessage() {
		List<String> parts = Replier.parts("c".repeat(4500));

		assertEquals(3, parts.size());
		assertTrue(parts.stream().allMatch(part -> part.length() <= Replier.MESSAGE_LENGTH));
	}

	@Test
	void aTriggeringMessage_IsAnsweredWithoutTheJudge() {
		answers.says("Hi Ann");
		Message mention = message(10L, "@Yui hi", true);

		replier.answer(mention, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		assertEquals(List.of(), judge.requests());
		assertEquals(1, answers.requests().size());
		verify(mention).reply("Hi Ann");
	}

	@Test
	void anAnswerWithYuisNameBeforeIt_IsPostedWithoutIt() {
		answers.says("Yui: Hi Ann");
		Message mention = message(10L, "@Yui hi", true);

		replier.answer(mention, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		verify(mention).reply("Hi Ann");
	}

	@Test
	void aStickerAlone_IsAnAnswer(CapturedOutput output) {
		agent.getEntry().setTools(List.of("assistant:sticker"));
		answers.calls("assistant_sticker", "{\"name\": \"Baka\"}").says("");
		Message teasing = message(14L, "@Yui you are silly", true);
		GuildSticker baka = mock(GuildSticker.class);
		when(baka.getName()).thenReturn("Baka");
		when(baka.isAvailable()).thenReturn(true);
		GuildMessageChannelUnion here = mock(GuildMessageChannelUnion.class);
		Guild guild = teasing.getGuild();
		SelfMember self = guild.getSelfMember();
		when(teasing.isFromGuild()).thenReturn(true);
		when(teasing.getGuildChannel()).thenReturn(here);
		when(guild.getStickers()).thenReturn(List.of(baka));
		when(self.hasPermission(here, Permission.MESSAGE_SEND)).thenReturn(true);
		MessageCreateAction sent = mock(MessageCreateAction.class);
		when(sent.mentionRepliedUser(false)).thenReturn(sent);
		when(sent.setAllowedMentions(List.of())).thenReturn(sent);
		when(teasing.replyStickers(baka)).thenReturn(sent);

		replier.answer(teasing, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		verify(sent).queue();
		verify(teasing, never()).reply(anyString());
		assertFalse(output.getOut().contains("unanswered"), output.getOut());
	}

	@Test
	void reactingToAListenedMessageAndAnsweringWithOnlySkip_PostsNothing(CapturedOutput output) {
		agent.getEntry().setTools(List.of("assistant:react"));
		judge.says("yes");
		answers.calls("react", "{\"emoji\": \"👍\"}").says("[skip]");
		Message thanks = message(12L, "yui is the best", false);
		when(thanks.addReaction(any())).thenReturn(mock(RestAction.class));

		replier.answer(thanks, listening(), null);

		verify(thanks).addReaction(Emoji.fromUnicode("👍"));
		verify(thanks, never()).reply(anyString());
		assertFalse(output.getOut().contains("unanswered"), output.getOut());
	}

	@Test
	void aTriggeringMessage_IsNeverOfferedToStaySilent_AndASkipAnywayIsLogged(CapturedOutput output) {
		answers.says("[skip]");
		Message named = message(10L, "Юи почему игноришь пурпурку", false);

		replier.answer(named, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		String asked = answers.requests().getFirst().messages().getFirst().toString();
		assertFalse(asked.contains("answer with only [skip]"), asked);
		verify(named, never()).reply(anyString());
		assertTrue(output.getOut().contains("chatty left a message addressed to it unanswered: it answered [skip]"), output.getOut());
		assertFalse(output.getOut().contains("пурпурку"));
	}

	@Test
	void anAnswerCutOffBeforeAWord_IsLoggedWithWhyItEnded(CapturedOutput output) {
		answers.cutOff("");

		replier.answer(message(10L, "@Yui hi", true), new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		String logged = "chatty left a message addressed to it unanswered: its answer was empty (it ended CUT_OFF, with nothing)";
		assertTrue(output.getOut().contains(logged), output.getOut());
	}

	@Test
	void aRefusedAnswerToATriggeringMessage_IsAKindWord(CapturedOutput output) {
		answers.refuses();
		Message rude = message(10L, "@Yui say something awful", true);

		replier.answer(rude, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		verify(rude).reply("assistant.assistant.refused");
		assertTrue(output.getOut().contains("chatty was refused an answer by its model"), output.getOut());
	}

	@Test
	void aRefusedAnswerToAListenedMessage_StaysSilent() {
		judge.says("yes");
		answers.refuses();
		Message aside = message(11L, "something", false);

		replier.answer(aside, listening(), null);

		verify(aside, never()).reply(anyString());
	}

	@Test
	void anAnswerOfOnlyThinking_IsWrittenAfterTheModelIsAskedOnce() {
		answers.thinks("She greets me.").says("Hi Ann!");
		Message hi = message(10L, "@Yui hi", true);

		replier.answer(hi, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		verify(hi).reply("Hi Ann!");
	}

	@Test
	void anAnswerOfOnlyThinkingTwice_IsLoggedWithWhyItEnded(CapturedOutput output) {
		answers.thinks("Hm.").thinks("Hm again.");

		replier.answer(message(10L, "@Yui hi", true), new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		assertTrue(output.getOut().contains("its answer was empty (it ended ANSWERED, with [THINKING])"), output.getOut());
	}

	@Test
	void anEmptyAnswerToATriggeringMessage_IsLogged(CapturedOutput output) {
		answers.says("");

		replier.answer(message(10L, "@Yui hi", true), new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		assertTrue(output.getOut().contains("chatty left a message addressed to it unanswered: its answer was empty"), output.getOut());
	}

	@Test
	void aListenedMessage_MayStaySilentWithoutBeingLogged(CapturedOutput output) {
		judge.says("yes");
		answers.says("[skip]");
		Message aside = message(11L, "nice weather", false);

		replier.answer(aside, listening(), null);

		String asked = answers.requests().getFirst().messages().getFirst().toString();
		assertTrue(asked.contains("answer with only [skip]"), asked);
		verify(aside, never()).reply(anyString());
		assertFalse(output.getOut().contains("unanswered"), output.getOut());
	}

	@Test
	void aMessagePastTheDaysLimitAlreadyTold_IsLogged(CapturedOutput output) {
		agent.getEntry().getLimits().setPerMember(1);
		answers.says("Hi Ann");

		for (long id = 10L; id <= 12L; id++) {
			replier.answer(message(id, "@Yui hi", true), new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);
			clock.add(Duration.ofMinutes(1));
		}

		assertTrue(output.getOut().contains("chatty leaves a message of 2 unanswered: the day's limit is reached and they were told"),
				output.getOut());
	}

	@Test
	void anAnswersCachedTokens_CountATenthTowardsTheDaysTokens() {
		agent.getEntry().getLimits().setTokensPerMember(1000);
		Usage cached = Usage.builder().cacheRead(5_000).build();
		answers.says("Hi Ann", cached).says("Hi again", cached);
		Message second = message(11L, "@Yui hi", true);
		Message third = message(12L, "@Yui hi", true);

		for (Message asked : List.of(message(10L, "@Yui hi", true), second, third)) {
			replier.answer(asked, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);
			clock.add(Duration.ofMinutes(1));
		}

		verify(second).reply("Hi again");
		verify(third).reply("assistant.assistant.spent");
	}

	@Test
	void aJudgementsCachedTokens_CountATenthTowardsTheDaysTokens() {
		agent.getEntry().getLimits().setTokensPerMember(1000);
		Usage cached = Usage.builder().cacheRead(5_000).build();
		judge.says("no", cached).says("no", cached);
		Message mention = message(13L, "@Yui hi", true);

		replier.answer(message(11L, "Bob, lunch?", false), listening(), null);
		replier.answer(message(12L, "Bob, pizza?", false), listening(), null);
		replier.answer(mention, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		assertEquals(2, judge.requests().size());
		verify(mention).reply("assistant.assistant.spent");
	}

	@Test
	void aReplyToAnOldMessageOfYui_ShowsWhatSheSaid() {
		answers.says("Yes, that one");
		Message old = message(1L, "Try the blue launcher.", false);
		when(old.getAuthor().getEffectiveName()).thenReturn("Yui");
		Message reply = message(13L, "@Yui which one?", true);
		when(reply.getReferencedMessage()).thenReturn(old);

		replier.answer(reply, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		String asked = answers.requests().getFirst().messages().getLast().toString();
		assertTrue(asked.contains("[a reply to Yui, who wrote: \"Try the blue launcher.\"]\n@Yui which one?"), asked);
	}

	@Test
	void aListenedMessageJudgedNotMeant_StaysSilentWithoutAnAnswer() {
		judge.says("no");
		Message aside = message(11L, "Bob, lunch?", false);

		replier.answer(aside, listening(), null);

		assertEquals(1, judge.requests().size());
		assertEquals(List.of(), answers.requests());
		verify(aside, never()).reply(anyString());
	}

	@Test
	void aListenedMessageJudgedMeant_IsAnswered() {
		judge.says("yes");
		answers.says("Pizza, of course");
		Message question = message(11L, "what would you eat?", false);

		replier.answer(question, listening(), null);

		assertEquals(1, answers.requests().size());
		verify(question).reply("Pizza, of course");
	}

	@Test
	void theJudge_AsksAboutYuisNameInTheServer() {
		judge.says("no");

		replier.answer(message(11L, "Bob, lunch?", false), listening(), null);

		String asked = judge.requests().getFirst().messages().getLast().toString();
		assertTrue(asked.contains("member-2: Bob, lunch?"), asked);
		assertTrue(asked.contains("Is the last message meant for Yui, the server's AI girl"), asked);
	}

	@Test
	void aListenedMessageWhoseJudgeFails_StaysSilentWithoutAnAnswer() {
		judge.fails(503, "overloaded");
		Message question = message(11L, "what would you eat?", false);

		replier.answer(question, listening(), null);

		assertEquals(List.of(), answers.requests());
		verify(question, never()).reply(anyString());
	}

	@Test
	void aMessageTriggeringAHelpAgent_IsAnsweredWithoutTheJudge() {
		answers.says("Delete the cache folder");
		Message mention = message(10L, "@Yui the launcher crashes", true);

		replier.answer(mention, new Addressing.Address(helper(true), GENERAL, Attention.ADDRESSED), null);

		assertEquals(List.of(), judge.requests());
		verify(mention).reply("Delete the cache folder");
	}

	@Test
	void aMessageJudgedARequestForHelp_IsAnswered(CapturedOutput output) {
		judge.says("yes");
		answers.says("Delete the cache folder");
		Message question = message(11L, "The launcher crashes when I press play, what do I do?", false);

		replier.answer(question, new Addressing.Address(helper(true), GENERAL, Attention.OVERHEARD), null);

		String asked = judge.requests().getFirst().messages().getLast().toString();
		assertTrue(asked.contains("Does the last message ask for help with the Aloft launcher"), asked);
		verify(question).reply("Delete the cache folder");
		assertTrue(output.getOut().contains("helper judged a message a request for help with"), output.getOut());
	}

	@Test
	void aRemarkToSomeoneElseJudgedNoRequestForHelp_StaysSilent(CapturedOutput output) {
		judge.says("no");
		Message bobs = message(1L, "My game froze", false);
		when(bobs.getAuthor().getEffectiveName()).thenReturn("Bob");
		Message again = message(11L, "Попробуй еще раз", false);
		when(again.getReferencedMessage()).thenReturn(bobs);

		replier.answer(again, new Addressing.Address(helper(true), GENERAL, Attention.OVERHEARD), null);

		String asked = judge.requests().getFirst().messages().getLast().toString();
		assertTrue(asked.contains("[a reply to Bob, who wrote: \"My game froze\"]\nПопробуй еще раз"), asked);
		assertEquals(List.of(), answers.requests());
		verify(again, never()).reply(anyString());
		assertTrue(output.getOut().contains("helper judged a message a request for help with 0.0: stays silent"), output.getOut());
	}

	@Test
	void thanksJudgedNoRequestForHelp_StaysSilent() {
		judge.says("no");
		Message thanks = message(11L, "спасибо", false);

		replier.answer(thanks, new Addressing.Address(helper(true), GENERAL, Attention.OVERHEARD), null);

		assertEquals(1, judge.requests().size());
		assertEquals(List.of(), answers.requests());
		verify(thanks, never()).reply(anyString());
	}

	@Test
	void aMessageAHelpAgentWithoutAJudgeOverheard_GoesToItsModelWhichMayStaySilent(CapturedOutput output) {
		answers.says("[skip]");
		Message thanks = message(11L, "спасибо", false);

		replier.answer(thanks, new Addressing.Address(helper(false), GENERAL, Attention.OVERHEARD), null);

		String told = answers.requests().getFirst().messages().getFirst().toString();
		assertTrue(told.contains("does not ask for help with your topics, answer with only [skip]"), told);
		verify(thanks, never()).reply(anyString());
		assertFalse(output.getOut().contains("unanswered"), output.getOut());
	}

	@Test
	void aMessageWithinTheCooldown_IsHeldAndOnlyTheLatestAnsweredWhenItEnds() {
		answers.says("Hi Ann");
		replier.answer(message(10L, "@Yui hi", true), new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);
		Message first = message(12L, "@Yui how are you", true);
		Message latest = message(13L, "@Yui what are you doing", true);

		replier.answer(first, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);
		replier.answer(latest, new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		assertEquals(1, answers.requests().size());
		answers.says("Drawing clouds");
		clock.add(Duration.ofSeconds(6));
		scheduler.runDue();
		assertEquals(2, answers.requests().size());
		verify(latest).reply("Drawing clouds");
		verify(first, never()).reply(anyString());
	}

	@Test
	void aMessageNamingTheAgentJudgedMeantForIt_IsAnsweredAsOneAddressingIt() {
		judge.says("yes");
		answers.says("Good morning!");
		Message hello = message(11L, "good morning yui", false);

		replier.answer(hello, named(), null);

		assertFalse(told().contains(Instructions.SKIP), told());
		verify(hello).reply("Good morning!");
	}

	@Test
	void aMessageAboutTheAgentAndNoCommand_StaysSilentWithoutAnAnswer(CapturedOutput output) {
		judge.says("no").says("no");

		replier.answer(message(11L, "yui was offline yesterday", false), named(), null);

		assertTrue(judge.requests().getLast().messages().toString().contains("/migrate"), judge.requests().toString());
		assertEquals(List.of(), answers.requests());
		assertFalse(output.getOut().contains("unanswered"), output.getOut());
	}

	@Test
	void aMessageAboutTheAgentWhoseCommandsCannotBeJudged_StaysSilent() {
		judge.says("no").fails(503, "overloaded");

		replier.answer(message(11L, "yui was offline yesterday", false), named(), null);

		assertEquals(List.of(), answers.requests());
	}

	@Test
	void aMessageAboutOneOfTheAgentsCommands_LetsItJoinIn() {
		judge.says("no").says("yes");
		answers.says("Yes! `/migrate` does that.");
		Message about = message(11L, "yui can move accounts now", false);

		replier.answer(about, named(), null);

		assertTrue(told().contains("talking about you"), told());
		assertFalse(told().contains(Instructions.SKIP), told());
		assertTrue(told().contains("/migrate"), told());
		verify(about).reply("Yes! `/migrate` does that.");
	}

	@Test
	void aMessageAboutOneOfSeveralCommands_LetsItTellOfThatOne() {
		commands.with("rooms", true);
		judge.says("no").says("yes").says("no").says("yes");
		answers.says("`/rooms` opens one.");

		replier.answer(message(11L, "yui can open a voice room for us", false), named(), null);

		assertTrue(told().contains("what this command of yours does:\n/rooms"), told());
	}

	@Test
	void aMessageAboutTheAgent_StaysUnheardByOneWithoutCommandsToTellOf() {
		agent.getEntry().setCommands(false);
		judge.says("no");

		replier.answer(message(11L, "yui was offline yesterday", false), named(), null);

		assertEquals(List.of(), answers.requests());
	}

	@Test
	void aRequestForHelpThatOnlySpeaksAboutYui_IsAnswered() {
		judge.says("no").says("yes");
		answers.says("Start with settings.yml");
		Message question = message(11L, "how do I set up yui?", false);

		replier.answer(question, new Addressing.Address(helper(true), GENERAL, Attention.NAMED), null);

		assertEquals(2, judge.requests().size());
		assertFalse(told().contains(Instructions.SKIP), told());
		verify(question).reply("Start with settings.yml");
	}

	@Test
	void aMessageNamingAnAgentWithoutAJudge_IsForTheAgentToTell() {
		answers.says("[skip]");
		Message about = message(11L, "yui was offline yesterday", false);

		replier.answer(about, new Addressing.Address(helper(false), GENERAL, Attention.NAMED), null);

		assertTrue(told().contains("When it is said to you"), told());
		verify(about, never()).reply(anyString());
	}

	@Test
	void aMessageNamingTheAgentWhoseJudgeFails_GoesToTheAgent() {
		judge.fails(503, "overloaded");
		answers.says("Hello!");
		Message hello = message(11L, "hello yui", false);

		replier.answer(hello, named(), null);

		verify(hello).reply("Hello!");
	}

	@Test
	void anAgentThatIsNotToKnowTheCommands_IsNotToldThem() {
		agent.getEntry().setCommands(false);
		answers.says("Hi Ann");

		replier.answer(message(10L, "@Yui hi", true), new Addressing.Address(agent, GENERAL, Attention.ADDRESSED), null);

		assertFalse(told().contains("/migrate"), told());
	}

	// What the agent's model was told of its first message.
	private String told() {
		return answers.requests().getFirst().messages().getFirst().toString();
	}

	private Addressing.Address named() {
		return new Addressing.Address(agent, GENERAL, Attention.NAMED);
	}

	private Addressing.Address listening() {
		return new Addressing.Address(agent, GENERAL, Attention.OVERHEARD);
	}

	// A chat agent with a judge over a chain of its own.
	private RunningAgent agent() {
		AgentEntry entry = entry(AgentMode.CHAT);
		entry.setListenJudge(quick());

		return agent("chatty", entry);
	}

	// A help agent about the launcher, with or without a request judge over the same chain.
	private RunningAgent helper(boolean judged) {
		AgentEntry entry = entry(AgentMode.HELP);
		entry.setTopics(List.of("the Aloft launcher"));
		if (judged) entry.setRequestJudge(quick());

		return agent("helper", entry);
	}

	private RunningAgent agent(String name, AgentEntry entry) {
		ProviderSettings main = ProviderSettings.builder().name("main").protocol("scripted").key("key").build();
		ProviderSettings judging = ProviderSettings.builder().name("judging").protocol("scripted").key("key").build();
		List<ChainSettings> chains = List.of(new ChainSettings("smart", List.of(ModelReference.parse("main/answer"))),
				new ChainSettings("cheap", List.of(ModelReference.parse("judging/judge"))));
		List<JudgeSettings> judges = List.of(JudgeSettings.chain("quick", "cheap"));
		ParleySettings models = new ParleySettings(List.of(main, judging), chains, judges, HealthSettings.defaults());
		Parley parley = Parley.of(models, List.of(scripted), clock);

		AgentSettings settings = AgentSettings.builder().name(name).chain("smart").instructions("You are Yui.").build();
		AgentParts parts = new AgentParts(parley, settings, new MemoryTranscript(), List.of());

		return new RunningAgent(name, entry, parts, null, null, ChatMessages.triggers(Heard::isMention), null, List.of());
	}

	private static AgentEntry entry(AgentMode mode) {
		AgentEntry entry = new AgentEntry();
		entry.setMode(mode);
		entry.setChannels(List.of(ChannelRef.of("100")));
		entry.setChain("smart");
		entry.setReadFiles(false);

		return entry;
	}

	private static MessageJudgeEntry quick() {
		MessageJudgeEntry judge = new MessageJudgeEntry();
		judge.setJudge("quick");

		return judge;
	}

	private Message message(long id, String text, boolean mentionsYui) {
		Message message = ChatMessages.message(id, general, ANN, text, mentionsYui);
		fluctlights.put(Fluctlight.builder().user(message.getAuthor()).primaryLanguage(DiscordLocale.ENGLISH_US).build());

		return message;
	}
}
