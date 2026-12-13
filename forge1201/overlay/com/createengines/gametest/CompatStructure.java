package com.createengines.gametest;

import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Hand-ported: the main build's check of an engine taken onto a Sable structure. No Sable build for 1.20.1 is known, so the
 * check that would call this never does; a call is a mistake and fails.
 */
final class CompatStructure {

	private CompatStructure() {
	}

	static void judge(GameTestHelper helper) {
		helper.fail("Create Aeronautics is loaded but the port has no Sable support");
	}
}
