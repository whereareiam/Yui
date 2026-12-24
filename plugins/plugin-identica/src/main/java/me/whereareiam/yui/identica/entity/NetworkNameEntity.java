package me.whereareiam.yui.identica.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * What a network last called itself, by the id it has in {@code settings.yml}.
 */
@Getter
@Entity
@Table(name = "identica_networks")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class NetworkNameEntity {
	@Id
	@Column(length = 32)
	private @NotNull String network;

	@Column(nullable = false, length = 64)
	private @NotNull String name;
}
