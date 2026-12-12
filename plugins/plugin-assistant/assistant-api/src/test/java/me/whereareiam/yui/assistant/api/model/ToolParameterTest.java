package me.whereareiam.yui.assistant.api.model;

import me.whereareiam.yui.assistant.api.type.ParameterKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ToolParameterTest {
	@Test
	void eachKind_SaysWhetherTheModelMustGiveIt() {
		assertEquals(new ToolParameter("subject", ParameterKind.TEXT, "About", true), ToolParameter.text("subject", "About"));
		assertEquals(new ToolParameter("note", ParameterKind.TEXT, "A note", false), ToolParameter.optionalText("note", "A note"));
		assertEquals(ParameterKind.WHOLE, ToolParameter.whole("count", "How many").getKind());
		assertEquals(ParameterKind.TEXTS, ToolParameter.texts("tags", "Tags").getKind());
	}
}
