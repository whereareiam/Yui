package me.whereareiam.yui.assistant.conversation.stage;

import lombok.Value;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.command.FixedCommandService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.AgentLimits;
import me.whereareiam.yui.assistant.chat.StaffButtons;
import me.whereareiam.yui.assistant.chat.StaffPick;
import me.whereareiam.yui.assistant.chat.StandingAlerts;
import me.whereareiam.yui.assistant.chat.answer.MessageFeatures;
import me.whereareiam.yui.assistant.chat.answer.MessageJudging;
import me.whereareiam.yui.assistant.chat.answer.Replier;
import me.whereareiam.yui.assistant.conversation.model.config.Rules;
import me.whereareiam.yui.assistant.conversation.stage.standin.CommandDescriptions;
import me.whereareiam.yui.common.limit.DefaultLimits;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.time.Clock;

/**
 * What decides whether a message is answered, and answers it: the plugin's own, on stand-ins for the rest of Yui.
 */
@Value
class Backstage {
	@NotNull Addressing addressing;
	@NotNull Replier replier;

	static @NotNull Backstage of(@NotNull Atlas atlas, @NotNull Clock clock, @NotNull Room room, @NotNull Rules rules) {
		InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		RequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(room.getGuild()), fluctlights);
		TextService texts = new CommandDescriptions(rules.getCommands());
		FixedCommandService commands = new FixedCommandService();
		rules.getCommands().keySet().forEach(command -> commands.with(command, !rules.getClosed().contains(command)));

		StandingAlerts alerts = new StandingAlerts(new StaffPick(), atlas, texts, new PlainEmbeds(), new RecordingAuditService());
		MessageFeatures features = new MessageFeatures(fluctlights, checks, new PluginCollection<>(AssistantTool.class), alerts,
				commands, texts);
		AgentLimits limits = new AgentLimits(
				new DefaultLimits(new StaticListableBeanFactory().getBeanProvider(LimitPersistence.class), clock), clock);
		StaffButtons staff = new StaffButtons(new IdleInteractionService(), texts, atlas);
		MessageJudging judging = new MessageJudging(limits, commands, texts);
		Replier replier = new Replier(new ManualScheduler(clock), texts, limits, judging, features, staff);

		return new Backstage(new Addressing(clock, checks, atlas), replier);
	}
}
