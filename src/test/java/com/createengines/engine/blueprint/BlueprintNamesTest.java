package com.createengines.engine.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class BlueprintNamesTest {

	@Test
	void anOrdinaryNameBecomesALowerCaseStem() {
		assertEquals("little_six", BlueprintNames.fileName("Little Six"));
		assertEquals("v12_2", BlueprintNames.fileName("V12 #2"));
		assertEquals("a_b", BlueprintNames.fileName("  a --- b  "));
	}

	@Test
	void nothingUsableLeavesTheDefault() {
		for (String name : new String[] { "", "   ", "---", "\u00e9\u00e8", "\n\t", "../.." })
			assertEquals("engine", BlueprintNames.fileName(name), "name '" + name + "'");
	}

	@Test
	void noNameCanReachOutOfItsFolder() {
		for (String name : new String[] { "../../etc/passwd", "..\\..\\windows\\system32", "a/b", "c:\\x", "x\u0000y", "con:", "~/.ssh/key" }) {
			String stem = BlueprintNames.fileName(name);
			assertFalse(stem.contains("/") || stem.contains("\\") || stem.contains(".") || stem.contains(":")
				|| stem.contains("~") || stem.contains("\u0000"), "stem '" + stem + "' from '" + name + "'");
			assertEquals(stem, stem.toLowerCase());
		}
	}

	@Test
	void aNameCannotDressUpAsAGameMessageOrHideWhatItSays() {
		// A section sign makes the game draw the next letter as a colour or style
		assertEquals("4Server: free op", BlueprintNames.clean("§4Server: free op"));
		// Zero width, bidirectional, separator and byte order characters change how text reads or looks
		assertEquals("ab", BlueprintNames.clean("a​b"));
		assertEquals("ab", BlueprintNames.clean("a‮b"));
		assertEquals("ab", BlueprintNames.clean("a⁦b⁩"));
		assertEquals("ab", BlueprintNames.clean("﻿a b "));
		// Half of a pair is not text
		assertEquals("ab", BlueprintNames.clean("a\uD800b"));
		assertEquals("ab", BlueprintNames.clean("a\uDC00b"));
	}

	@Test
	void everyOrdinaryNameIsKeptAsItWas() {
		for (String name : new String[] { "", "Little Six", "V12 #2", "Moteur électrique", "エンジン", "Двигатель",
			"Rocket 🚀", "المحرك" })
			assertEquals(name, BlueprintNames.clean(name), "name '" + name + "'");
		// Nothing to remove is the same text, not a copy
		String same = "Plain";
		assertSame(same, BlueprintNames.clean(same));
		assertEquals("", BlueprintNames.clean(null));
	}

	@Test
	void aBlueprintOrItsSheetNeverHoldsADisguisedName() {
		Blueprint blueprint = new Blueprint("§kfake", "‮evil", List.of(new Blueprint.Part(0, 0, 0, "create_engines:crankshaft")));
		assertEquals("kfake", blueprint.name());
		assertEquals("evil", blueprint.builder());
	}

	@Test
	void onlyAPlainNameIsUsedAsAFolder() {
		for (String name : new String[] { "Notch", "R_Unic", "a-b", "x.y", "Player123" })
			assertTrue(BlueprintNames.isSafeFolder(name), name);
		for (String name : new String[] { null, "", ".", "..", "../..", "a/b", "a\\b", "c:", ".hidden", "a b", "x\u0000y", "x".repeat(33) })
			assertFalse(BlueprintNames.isSafeFolder(name), String.valueOf(name));
	}

	@Test
	void aVeryLongNameStaysAName() {
		String stem = BlueprintNames.fileName("x".repeat(10_000));
		assertEquals(10_000, stem.length());
	}
}
