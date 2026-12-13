package me.whereareiam.yui.rooms.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Keeps a set of Discord ids in one column, separated by commas: the roles of a setup, read and written only with it.
 */
@Converter
public class IdsConverter implements AttributeConverter<Set<Long>, String> {
	@Override
	public String convertToDatabaseColumn(Set<Long> ids) {
		return ids == null ? "" : ids.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
	}

	@Override
	public Set<Long> convertToEntityAttribute(String column) {
		if (column == null || column.isBlank()) return Set.of();

		return Arrays.stream(column.split(",")).map(String::strip).map(Long::parseLong).collect(Collectors.toUnmodifiableSet());
	}
}
