package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * The designer and the pack run other mods' blocks outside the world, where they may throw. What must hold when they do is read from
 * the source: a failure cannot be staged in a GameTest without an error in the log, which fails the run.
 */
class OtherModsCodeTest {

	private static final Path SOURCE = Path.of("src/main/java/com/createengines");

	/** A block is paid for as soon as it stands: one whose own code then threw was left standing for nothing. */
	@Test
	void aBlockSetDownIsPaidForBeforeAnyOtherCodeRuns() throws IOException {
		String text = Files.readString(SOURCE.resolve("content/pack/designer/DesignerEditor.java"));
		int stands = text.indexOf("design.setBlock(placing.target(), placing.state(), 3)");
		int paid = text.indexOf("hand.set(held.copyWithCount(", stands);
		assertTrue(stands > 0 && paid > stands, "the block is paid for");
		for (String other : new String[] {"joinPipes(design", "DesignerHands.placed(", "sound(player, design, placing.target()"})
			assertTrue(text.indexOf(other, stands) > paid, other + " runs before the block is paid for");
	}

	/** A renderer that throws leaves its poses pushed; on the frame's own stack the game crashes over them. */
	@Test
	void aBlockIsNeverDrawnOnTheFramesOwnPoses() throws IOException {
		assertTrue(read("client/PackedEngineRenderer.java").contains("renderer.render(entity, partialTicks, own, "));
		for (String file : new String[] {"client/designer/DesignerGhost.java", "client/designer/DesignerViewport.java"})
			assertTrue(read(file).contains("AnimationTickHolder.getPartialTicks(), SparePose.of(ms), "), file);
	}

	private static String read(String file) throws IOException {
		return Files.readString(SOURCE.resolve(file));
	}
}
