package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.createengines.compat.pym.PymScale;
import com.misterblusky9.pym.api.client.ScaledSound;

/**
 * Holds the bridge that keeps Pym from time-stretching an engine note (docs/COMPAT.md, Pym). Pym asks a sound that implements
 * its {@code ScaledSound} for a scale, and passes the stream of one that answers "none" straight through; stretched, a live
 * synth is late by 93 to 163 ms. The sound classes are read as bytes, not loaded: they extend the game's sound classes, which
 * a unit test does not have.
 */
class PymSoundBridgeTest {

	private static String classFile(String name) throws IOException {
		try (InputStream in = PymSoundBridgeTest.class.getResourceAsStream("/com/createengines/compat/pym/" + name + ".class")) {
			assertTrue(in != null, name + " is missing");
			return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
		}
	}

	private static final String PYM_INTERFACE = ScaledSound.class.getName().replace('.', '/');

	@Test
	void theNoteImplementsPymsInterfaceAndExtendsTheNote() throws IOException {
		String note = classFile("PymBridge$UnscaledNote");
		assertTrue(note.contains(PYM_INTERFACE), "the note must implement ScaledSound");
		assertTrue(note.contains("com/createengines/content/EngineNoteSound"), "and be an engine note");
		assertTrue(note.contains("soundScale"), "and answer its scale");
	}

	@Test
	void theRoomVoiceImplementsPymsInterfaceAndExtendsTheRoomVoice() throws IOException {
		String room = classFile("PymBridge$UnscaledRoom");
		assertTrue(room.contains(PYM_INTERFACE), "the room voice must implement ScaledSound");
		assertTrue(room.contains("com/createengines/content/EngineNoteSound$Room"), "and be the room voice");
		assertTrue(room.contains("soundScale"), "and answer its scale");
	}

	@Test
	void theAnswerIsNotANumberSoPymFindsNoScaleToStretchFor() {
		assertTrue(Double.isNaN(PymScale.NONE), "an answer Pym can use would shift and stretch the note");
		assertFalse(PymScale.NONE == 1.0);
	}

	@Test
	void theBridgeIsTheOnlyClassThatNamesPym() throws IOException {
		// PymCompat is what the note loads; naming Pym there would fail a game without it
		assertFalse(classFile("PymCompat").contains("com/misterblusky9"));
		assertFalse(classFile("PymScale").contains("com/misterblusky9"));
		assertEquals(-1, classFile("PymScale").indexOf("net/minecraft"));
	}
}
