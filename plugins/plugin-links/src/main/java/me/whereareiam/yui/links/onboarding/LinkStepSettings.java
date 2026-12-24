package me.whereareiam.yui.links.onboarding;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.links.api.model.LinkTarget;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What is written with the step {@code links} where Onboarding's settings list it.
 *
 * <pre>{@code
 * - links: { accounts: [identica:lantern] }
 * }</pre>
 */
@Getter
public class LinkStepSettings {
	/**
	 * What members are asked to link an account of, in that order.
	 */
	private final @NotNull List<LinkTarget> accounts;

	@JsonCreator
	public LinkStepSettings(@JsonProperty("accounts") @Nullable List<LinkTarget> accounts) {
		this.accounts = accounts == null ? List.of() : accounts.stream().distinct().toList();
	}
}
