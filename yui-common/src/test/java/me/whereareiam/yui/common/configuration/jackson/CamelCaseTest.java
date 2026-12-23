package me.whereareiam.yui.common.configuration.jackson;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CamelCaseTest {
	@Test
	void fromConstant_WritesCamelCase() {
		assertEquals("devBuilds", CamelCase.fromConstant("DEV_BUILDS"));
		assertEquals("yui", CamelCase.fromConstant("YUI"));
	}

	@Test
	void toConstant_ReadsCamelCase() {
		assertEquals("DEV_BUILDS", CamelCase.toConstant("devBuilds"));
		assertEquals("PLUGINS", CamelCase.toConstant("plugins"));
	}
}
