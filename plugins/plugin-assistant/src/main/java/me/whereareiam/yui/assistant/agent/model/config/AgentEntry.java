package me.whereareiam.yui.assistant.agent.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.parley.type.ScopeKind;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.KnowledgeEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.StandingEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One agent of {@code agents/}, by its name: where and when it speaks, which chain it asks, whose history it sees,
 * and what it has besides: standing and knowledge. Without {@code scope}, a help agent sees its thread and a chat
 * agent its channel.
 *
 * <pre>{@code
 * helper:
 *   mode: help
 *   channels: [help]
 *   chain: smart
 *   instructions: |
 *     You are Yui, the helper of this server. Answer questions about Yui from your knowledge.
 * }</pre>
 */
@Getter
@Setter
public class AgentEntry {
	private @NotNull AgentMode mode = AgentMode.CHAT;

	/**
	 * The channels it speaks in, as Atlas names or ids: text channels, or forums whose posts it answers.
	 */
	private @NotNull List<ChannelRef> channels = new ArrayList<>();

	private @NotNull String chain = "";

	/**
	 * What it helps with; it declines what lies outside them.
	 */
	private @NotNull List<String> topics = new ArrayList<>();

	/**
	 * The most tokens one of its answers may have.
	 */
	@JsonProperty("max-reply")
	private @Nullable Integer maxReply;
	private @Nullable ScopeKind scope;
	private @NotNull String instructions = "";
	private int history = 30;

	/**
	 * How old an earlier message may be for it to read it, beside {@code history}, its count; without it, any age.
	 */
	@JsonProperty("history-age")
	private @Nullable Duration historyAge;

	@JsonProperty("tool-rounds")
	private int toolRounds = 6;

	/**
	 * What addresses it: conditions about the message ({@code assistant:words}, {@code assistant:mention}, ...) and
	 * about its author (Yui's {@code role}, {@code permission}, ...); without them a mention or a reply.
	 */
	private @Nullable Requirements triggers;

	/**
	 * What makes it consider a message that did not trigger it, in the same conditions, such as its name: the message may
	 * be about it, so its judge decides whether it is said to it, and if not, it stays silent or joins in with what a command does.
	 */
	private @Nullable Requirements considers;

	/**
	 * Whether it knows Yui's commands, as {@code /help} lists them, and which of them the member may use.
	 */
	private boolean commands = true;

	/**
	 * How long it keeps listening to a chat channel after it was addressed there.
	 */
	private @NotNull Duration listen = Duration.ofMinutes(3);

	/**
	 * The judge that decides, while a chat agent only listens, whether a message is meant for it; without it the agent
	 * itself decides, at the price of a full answer.
	 */
	@JsonProperty("listen-judge")
	private @Nullable MessageJudgeEntry listenJudge;

	/**
	 * The judge that decides whether a message that did not trigger a help agent asks for help with its topics; without
	 * it the agent itself decides, at the price of a full answer.
	 */
	@JsonProperty("request-judge")
	private @Nullable MessageJudgeEntry requestJudge;

	/**
	 * The persona whose file in {@code personas/} its instructions start with, after the house rules.
	 */
	private @Nullable String persona;

	/**
	 * Paragraphs that join its instructions while their conditions hold.
	 */
	private @NotNull List<PieceEntry> behaviour = new ArrayList<>();

	/**
	 * The general tools it may call, as {@code <plugin id>:<name>}: {@code assistant:now}, {@code assistant:roll},
	 * {@code assistant:pick}, {@code assistant:member_info}, or one a plugin offers.
	 */
	private @NotNull List<String> tools = new ArrayList<>();

	/**
	 * Whether it reads text files attached to a message, such as crash logs.
	 */
	@JsonProperty("read-files")
	private boolean readFiles = true;

	private @NotNull LimitsEntry limits = new LimitsEntry();
	private @Nullable StaffEntry staff;

	/**
	 * Which of the server's own emojis it may write as {@code :name:}, and what they show.
	 */
	private @NotNull EmojisEntry emojis = new EmojisEntry();

	private @Nullable StandingEntry standing;
	private @Nullable MemoryEntry memory;
	private @Nullable KnowledgeEntry knowledge;

	/**
	 * The most tokens one of its answers may have: the file's {@code max-reply}, or 400 for a chat agent and 1500 for a
	 * help agent.
	 *
	 * @return the most tokens
	 */
	public int getMaxReply() {
		if (maxReply != null) return maxReply;

		return mode == AgentMode.HELP ? 1500 : 400;
	}

	/**
	 * The judge of the messages that did not trigger it: its {@code request-judge} when it helps, its
	 * {@code listen-judge} when it chats.
	 *
	 * @return the judge, or {@code null} when the agent decides itself
	 */
	public @Nullable MessageJudgeEntry judge() {
		return mode == AgentMode.HELP ? requestJudge : listenJudge;
	}

	/**
	 * Whose history it sees: the file's {@code scope}, or by its mode when the file names none.
	 *
	 * @return the scope
	 */
	public @NotNull ScopeKind getScope() {
		if (scope != null) return scope;

		return mode == AgentMode.HELP ? ScopeKind.THREAD : ScopeKind.CHANNEL;
	}
}
