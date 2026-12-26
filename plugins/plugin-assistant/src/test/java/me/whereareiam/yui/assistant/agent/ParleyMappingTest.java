package me.whereareiam.yui.assistant.agent;

import me.whereareiam.parley.feature.knowledge.sandbox.model.SandboxPart;
import me.whereareiam.parley.feature.knowledge.source.files.FilesSource;
import me.whereareiam.parley.feature.knowledge.source.git.GitSource;
import me.whereareiam.parley.feature.standing.points.model.GrudgeSettings;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.judge.JudgeSettings;
import me.whereareiam.parley.model.judge.ListenSettings;
import me.whereareiam.parley.model.provider.ChainModel;
import me.whereareiam.parley.model.provider.ModelReference;
import me.whereareiam.parley.model.provider.ProviderSettings;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.KnowledgeEntry;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.SourceEntry;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.agent.model.config.MessageJudgeEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.BandEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.GrudgeEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.StandingEntry;
import me.whereareiam.yui.assistant.model.config.AssistantSettings;
import me.whereareiam.yui.assistant.model.config.ChainModelEntry;
import me.whereareiam.yui.assistant.model.config.JudgeEntry;
import me.whereareiam.yui.assistant.model.config.ProviderEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParleyMappingTest {
	@Test
	void aStandingWithoutAJudge_IsRefused() {
		StandingEntry standing = standing();
		standing.setJudge("");

		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.points(standing));
	}

	@Test
	void grudges_LastUnlessTheStandingSaysHowTheyHeal() {
		StandingEntry standing = standing();
		assertEquals(GrudgeSettings.lasting(), ParleyMapping.points(standing).getGrudges());

		standing.setGrudges(grudges("hurt"));
		assertEquals(new GrudgeSettings(5, "hurt", java.time.Duration.ofDays(1)), ParleyMapping.points(standing).getGrudges());
	}

	@Test
	void anApologyThatLiftsToAnUnknownBand_IsRefused() {
		StandingEntry standing = standing();
		standing.setGrudges(grudges("sulky"));

		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.points(standing));
	}

	@Test
	void theProvidersAndChains_BecomeParleysSettings() {
		ProviderEntry willow = new ProviderEntry();
		willow.setUrl("https://api.hiwillow.tech/v1");
		willow.setKey("key");
		willow.setTimeout(Duration.ofSeconds(30));
		willow.setBalanceMarkers(List.of("insufficient balance"));
		AssistantSettings settings = new AssistantSettings();
		settings.setProviders(Map.of("willow", willow));
		settings.setChains(Map.of("cheap", List.of(ChainModelEntry.of("willow/glm-5.4"))));

		ParleySettings parley = ParleyMapping.settings(settings);

		ProviderSettings provider = parley.getProviders().getFirst();
		assertEquals("openai", provider.getProtocol());
		assertEquals(java.time.Duration.ofSeconds(30), provider.getTimeout());
		assertEquals(List.of("insufficient balance"), provider.getBalanceMarkers());
		assertEquals(List.of(ChainModel.parse("willow/glm-5.4")), parley.getChains().getFirst().getModels());
		assertEquals(java.time.Duration.ofMinutes(30), parley.getHealth().getOutOfBalance());
	}

	@Test
	void anAgent_TakesItsChainHistoryAndInstructions() {
		AgentEntry entry = entry(AgentMode.HELP);
		entry.setHistory(12);

		AgentSettings settings = ParleyMapping.agent("helper", entry, "Rules\n\nYou are Yui.");

		assertEquals("smart", settings.getChain());
		assertEquals(12, settings.getHistoryLimit());
		assertEquals("Rules\n\nYou are Yui.", settings.getInstructions());
	}

	@Test
	void theJudges_BecomeParleysJudgesOfAModelOrAChain() {
		AssistantSettings settings = new AssistantSettings();
		settings.setJudges(Map.of("jev", judge("typesafe/jev-latest", null)));
		JudgeSettings jev = ParleyMapping.settings(settings).getJudges().getFirst();
		settings.setJudges(Map.of("quick", judge(null, "cheap")));
		JudgeSettings quick = ParleyMapping.settings(settings).getJudges().getFirst();

		assertEquals(JudgeSettings.model("jev", ModelReference.parse("typesafe/jev-latest")), jev);
		assertEquals(JudgeSettings.chain("quick", "cheap"), quick);
	}

	@Test
	void aJudgeNamingBothAModelAndAChain_IsRefused() {
		AssistantSettings settings = new AssistantSettings();
		settings.setJudges(Map.of("jev", judge("typesafe/jev-latest", "cheap")));

		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.settings(settings));
	}

	@Test
	void aListenJudge_AsksAboutYuisNameInTheServerWithItsThreshold() {
		MessageJudgeEntry judge = messageJudge("jev");
		judge.setThreshold(0.7);
		AgentEntry entry = entry(AgentMode.CHAT);
		entry.setListenJudge(judge);

		ListenSettings settings = ParleyMapping.judge(judge, entry, "Yui");

		assertEquals("jev", settings.getJudge());
		assertEquals(0.7, settings.getThreshold());
		assertEquals(8, settings.getLines());
		assertTrue(settings.getQuestion().startsWith("Is the last message meant for Yui, the server's AI girl:"), settings.getQuestion());
	}

	@Test
	void aRequestJudge_AsksWhetherTheMessageAsksForHelpWithTheTopics() {
		AgentEntry entry = entry(AgentMode.HELP);
		entry.setTopics(List.of("the Aloft launcher", "mods"));
		entry.setRequestJudge(messageJudge("jev"));

		ListenSettings settings = ParleyMapping.judge(entry.getRequestJudge(), entry, "Yui");

		assertTrue(settings.getQuestion().startsWith("Does the last message ask for help with the Aloft launcher, mods:"),
				settings.getQuestion());
		assertEquals("helper", ParleyMapping.agent("helper", entry, "").getName());
	}

	@Test
	void aJudgeOfTheOtherMode_IsRefused() {
		AgentEntry help = entry(AgentMode.HELP);
		help.setListenJudge(messageJudge("jev"));
		AgentEntry chat = entry(AgentMode.CHAT);
		chat.setRequestJudge(messageJudge("jev"));

		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.agent("helper", help, ""));
		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.agent("chatty", chat, ""));
	}

	@Test
	void aRequestJudgeOfAnAgentWithoutTopics_IsRefused() {
		AgentEntry entry = entry(AgentMode.HELP);
		entry.setRequestJudge(messageJudge("jev"));

		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.agent("helper", entry, ""));
	}

	@Test
	void anAgentsHistoryAge_LimitsHowOldItsHistoryMayBe() {
		AgentEntry entry = entry(AgentMode.CHAT);
		entry.setHistoryAge(Duration.ofMinutes(15));

		assertEquals(java.time.Duration.ofMinutes(15), ParleyMapping.agent("chatty", entry, "").getHistoryAge());
	}

	@Test
	void anAgentWithoutAHistoryAge_ReadsItsHistoryWhateverItsAge() {
		assertNull(ParleyMapping.agent("helper", entry(AgentMode.HELP), "").getHistoryAge());
		assertNull(ParleyMapping.agent("chatty", entry(AgentMode.CHAT), "").getHistoryAge());
	}

	@Test
	void theSources_BecomeSandboxPartsWithFoldersInThePluginsFolder() {
		SourceEntry yui = new SourceEntry();
		yui.setName("yui");
		yui.setGit("https://github.com/whereareiam/Yui");
		yui.setRef("dev");
		yui.setInclude(List.of("docs/**"));
		SourceEntry notes = new SourceEntry();
		notes.setName("notes");
		notes.setFiles("notes/helper");
		KnowledgeEntry knowledge = new KnowledgeEntry();
		knowledge.setSources(List.of(yui, notes));

		List<SandboxPart> parts = ParleyMapping.parts(knowledge, ConfigPath.of(Path.of("/data/assistant")));

		assertInstanceOf(GitSource.class, parts.get(0).getSource());
		assertEquals(List.of("docs/**"), parts.get(0).getInclude());
		assertInstanceOf(FilesSource.class, parts.get(1).getSource());
		assertEquals("notes", parts.get(1).getSource().name());
	}

	@Test
	void aSourceNamingBothARepositoryAndAFolder_IsRefused() {
		SourceEntry both = new SourceEntry();
		both.setGit("https://github.com/whereareiam/Yui");
		both.setFiles("notes");
		KnowledgeEntry knowledge = new KnowledgeEntry();
		knowledge.setSources(List.of(both));

		assertThrows(IllegalArgumentException.class, () -> ParleyMapping.parts(knowledge, ConfigPath.of(Path.of("/data"))));
	}

	@Test
	void aFolderSourceOutsideThePluginsFolder_IsRefused() {
		for (String path : List.of("/etc", "../../secrets", ".")) {
			SourceEntry outside = new SourceEntry();
			outside.setName("notes");
			outside.setFiles(path);
			KnowledgeEntry knowledge = new KnowledgeEntry();
			knowledge.setSources(List.of(outside));
			ConfigPath files = ConfigPath.of(Path.of("/data/assistant"));

			assertThrows(IllegalArgumentException.class, () -> ParleyMapping.parts(knowledge, files), path);
		}
	}

	private static JudgeEntry judge(String model, String chain) {
		JudgeEntry judge = new JudgeEntry();
		judge.setModel(model);
		judge.setChain(chain);

		return judge;
	}

	private static MessageJudgeEntry messageJudge(String name) {
		MessageJudgeEntry judge = new MessageJudgeEntry();
		judge.setJudge(name);

		return judge;
	}

	private static AgentEntry entry(AgentMode mode) {
		AgentEntry entry = new AgentEntry();
		entry.setMode(mode);
		entry.setChain("smart");
		entry.setInstructions("You are Yui.");

		return entry;
	}

	private static StandingEntry standing() {
		StandingEntry standing = new StandingEntry();
		standing.setJudge("jev");
		standing.setBands(List.of(band("angry", -50), band("hurt", -15), band("neutral", 100)));

		return standing;
	}

	private static GrudgeEntry grudges(String forgiven) {
		GrudgeEntry grudges = new GrudgeEntry();
		grudges.setFade(5);
		grudges.setForgiven(forgiven);

		return grudges;
	}

	private static BandEntry band(String name, int upTo) {
		BandEntry band = new BandEntry();
		band.setName(name);
		band.setUpTo(upTo);

		return band;
	}
}
