package me.whereareiam.yui.rooms.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import net.dv8tion.jda.api.interactions.DiscordLocale;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Keeps a set of languages in one column as their tags ({@code de,en-US}): the languages of a setup, read and written
 * only with it. A tag Discord no longer knows is left out.
 */
@Converter
public class LanguagesConverter implements AttributeConverter<Set<DiscordLocale>, String> {
	@Override
	public String convertToDatabaseColumn(Set<DiscordLocale> languages) {
		return languages == null ? "" : languages.stream().map(DiscordLocale::getLocale).sorted().collect(Collectors.joining(","));
	}

	@Override
	public Set<DiscordLocale> convertToEntityAttribute(String column) {
		if (column == null || column.isBlank()) return Set.of();

		return Arrays.stream(column.split(","))
				.map(String::strip)
				.map(DiscordLocale::from)
				.filter(language -> language != DiscordLocale.UNKNOWN)
				.collect(Collectors.toUnmodifiableSet());
	}
}
