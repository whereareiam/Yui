package me.whereareiam.yui.assistant.agent.standing.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code standing} of an agent: members' points between {@code lowest} and {@code highest}, moved by at most
 * {@code max-delta} a message, the bands that set its tone, and the band in which it calls for help.
 */
@Getter
@Setter
public class StandingEntry {
	private int lowest = -100;
	private int highest = 100;

	@JsonProperty("max-delta")
	private int maxDelta = 5;

	private @NotNull List<BandEntry> bands = new ArrayList<>();

	private @Nullable AlertEntry alert;
}
