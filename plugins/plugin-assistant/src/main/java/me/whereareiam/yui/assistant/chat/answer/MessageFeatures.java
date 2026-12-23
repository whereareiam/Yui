package me.whereareiam.yui.assistant.chat.answer;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.feature.profile.tool.ProfileFeature;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.model.ToolContext;
import me.whereareiam.yui.assistant.behaviour.AttentionFeature;
import me.whereareiam.yui.assistant.behaviour.CommandsFeature;
import me.whereareiam.yui.assistant.behaviour.SituationalFeature;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.StandingAlerts;
import me.whereareiam.yui.assistant.tool.DiscordProfiles;
import me.whereareiam.yui.assistant.tool.ReactionFeature;
import me.whereareiam.yui.assistant.tool.ServerEmojis;
import me.whereareiam.yui.assistant.tool.StaffFeature;
import me.whereareiam.yui.assistant.tool.StickerFeature;
import me.whereareiam.yui.assistant.tool.plugin.PluginToolsFeature;
import me.whereareiam.yui.assistant.type.OwnTool;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * What an agent has for one message only: its situational pieces checked against the message and its author, Yui's
 * commands and which of them the member may use, the member's profile, the staff button of a help agent, reactions to
 * the message, the server's emojis and stickers, the tools plugins offer, the watch of the member's standing, and, for a
 * message not surely meant for it, that it may stay silent.
 */
@Component
@RequiredArgsConstructor
public class MessageFeatures {
	private final @NotNull FluctlightService fluctlights;
	private final @NotNull RequirementChecks checks;
	private final @NotNull PluginCollection<AssistantTool> tools;
	private final @NotNull StandingAlerts alerts;
	private final @NotNull CommandService commands;
	private final @NotNull TextService texts;

	/**
	 * The features of an agent bound to a message.
	 *
	 * @param address the agent and how the message concerns it
	 * @param message the message, by a member of the server
	 * @param heard   the message as its triggers judge it
	 * @return completes with the features once the agent's pieces and the commands were checked
	 */
	public @NotNull CompletableFuture<BoundFeatures> of(@NotNull Addressing.Address address, @NotNull Message message,
														@NotNull Heard heard) {
		CompletableFuture<SituationalFeature> pieces = SituationalFeature.of(address.getAgent().getPieces(), checks, message, heard);
		if (!address.getAgent().getEntry().isCommands())
			return pieces.thenApply(situational -> bound(address, message, List.of(situational)));

		return pieces.thenCombine(CommandsFeature.of(commands, texts, message),
				(situational, known) -> bound(address, message, List.of(situational, known)));
	}

	private BoundFeatures bound(Addressing.Address address, Message message, List<AgentFeature> checked) {
		RunningAgent agent = address.getAgent();
		List<AgentFeature> features = new ArrayList<>(checked);
		features.add(new AttentionFeature(agent.getEntry().getMode(), address.getAttention(), address.getCommand()));

		agent.standing(message.getGuild().getSelfMember().getEffectiveName()).ifPresent(features::add);

		List<String> named = agent.getEntry().getTools();
		if (named.contains(OwnTool.MEMBER_INFO.getId())) features.add(new ProfileFeature(new DiscordProfiles(message, fluctlights)));
		StaffFeature staff = agent.getEntry().getStaff() == null ? null : new StaffFeature();

		ReactionFeature reactions = named.contains(OwnTool.REACT.getId()) ? new ReactionFeature(message) : null;
		boolean server = message.isFromGuild();
		ServerEmojis emojis = server ? new ServerEmojis(message.getGuild().getEmojis(), agent.getEntry().getEmojis()) : null;
		StickerFeature stickers = server && named.contains(OwnTool.STICKER.getId()) ? new StickerFeature(message) : null;

		Stream.of(staff, reactions, emojis, stickers).filter(Objects::nonNull).forEach(features::add);

		List<String> offered = named.stream().filter(tool -> OwnTool.of(tool).isEmpty()).toList();
		if (!offered.isEmpty() && message.getMember() != null)
			features.add(new PluginToolsFeature(offered, tools, new ToolContext(agent.getName(), message, message.getMember())));

		return new BoundFeatures(features, staff, reactions, StandingWatch.of(agent, message, alerts), emojis, stickers);
	}
}
