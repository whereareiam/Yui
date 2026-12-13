package me.whereareiam.yui.assistant.chat.answer;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.feature.profile.tool.ProfileFeature;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.model.ToolContext;
import me.whereareiam.yui.assistant.behaviour.SituationalFeature;
import me.whereareiam.yui.assistant.tool.DiscordProfiles;
import me.whereareiam.yui.assistant.tool.PluginToolsFeature;
import me.whereareiam.yui.assistant.tool.StaffFeature;
import me.whereareiam.yui.assistant.type.OwnTool;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What an agent has for one message only: its situational pieces checked against the message and its author, the
 * member's profile, the staff button of a help agent, and the tools plugins offer.
 */
@Component
@RequiredArgsConstructor
public class MessageFeatures {
	private final @NotNull FluctlightService fluctlights;
	private final @NotNull PluginCollection<AssistantTool> tools;

	/**
	 * The features of an agent bound to a message.
	 *
	 * @param agent   the agent
	 * @param message the message, by a member of the server
	 * @param heard   the message as its triggers judge it
	 * @return the features
	 */
	public @NotNull BoundFeatures of(@NotNull RunningAgent agent, @NotNull Message message, @NotNull Heard heard) {
		List<AgentFeature> features = new ArrayList<>();
		Optional<Actor> actor = fluctlights.get(message.getAuthor().getIdLong())
				.map(fluctlight -> new Actor(message.getAuthor(), message.getMember(), fluctlight));
		if (!agent.getPieces().isEmpty() && actor.isPresent()) {
			Situation situation = Situation.of(PermissionParts.ACTOR, actor.get()).and(TriggerParts.HEARD, heard);
			features.add(new SituationalFeature(agent.getPieces(), situation));
		}

		List<String> named = agent.getEntry().getTools();
		if (named.contains(OwnTool.MEMBER_INFO.getId())) features.add(new ProfileFeature(new DiscordProfiles(message, fluctlights)));
		StaffFeature staff = agent.getEntry().getStaff() == null ? null : new StaffFeature();
		if (staff != null) features.add(staff);

		List<String> offered = named.stream().filter(tool -> OwnTool.of(tool).isEmpty()).toList();
		if (!offered.isEmpty() && message.getMember() != null)
			features.add(new PluginToolsFeature(offered, tools, new ToolContext(agent.getName(), message, message.getMember())));

		return new BoundFeatures(features, staff);
	}
}
