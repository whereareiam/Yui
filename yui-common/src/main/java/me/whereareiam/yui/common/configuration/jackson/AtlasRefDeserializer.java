package me.whereareiam.yui.common.configuration.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.ContextualDeserializer;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.exception.AtlasException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Reads a reference a setting writes, a name or an id, and checks a name against Atlas at once: one Atlas does not know,
 * or one without the reference's kind, fails the file with the setting's path. A setting of one thing refuses a name
 * that stands for several; in a list a name may stand for several.
 *
 * @param <T> the reference's type, such as {@code RoleRef}
 */
final class AtlasRefDeserializer<T extends AtlasRef> extends StdScalarDeserializer<T> implements ContextualDeserializer {
	private final transient @NotNull Function<String, T> make;
	private final transient @NotNull Supplier<Atlas> atlas;
	private final boolean single;

	AtlasRefDeserializer(@NotNull Class<T> type, @NotNull Function<String, T> make, @NotNull Supplier<Atlas> atlas, boolean single) {
		super(type);
		this.make = make;
		this.atlas = atlas;
		this.single = single;
	}

	@Override
	public @NotNull JsonDeserializer<?> createContextual(@NotNull DeserializationContext context, @Nullable BeanProperty property) {
		boolean one = property == null || !property.getType().isContainerType();
		@SuppressWarnings("unchecked") Class<T> type = (Class<T>) handledType();

		return new AtlasRefDeserializer<>(type, make, atlas, one);
	}

	@Override
	public @Nullable T deserialize(@NotNull JsonParser parser, @NotNull DeserializationContext context) throws IOException {
		String text = parser.getValueAsString();
		if (text == null || text.isBlank()) return null;

		T ref = make.apply(text.trim());
		if (ref.isId()) return ref;

		try {
			Set<Long> ids = atlas.get().ids(ref);
			if (single && ids.size() > 1)
				return context.reportInputMismatch(this, "atlas: %s stands for %d %s where one %s goes", ref, ids.size(),
						ref.kind().plural(), ref.kind().singular());
		} catch (AtlasException exception) {
			return context.reportInputMismatch(this, "%s", exception.getMessage());
		}

		return ref;
	}
}
