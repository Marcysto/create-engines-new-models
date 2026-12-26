package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** State kept outside any world: what ages it and what clears it, read from the source since neither can run without a game. */
class SessionStateTest {

	private static final Path SOURCE = Path.of("src/main/java/com/createengines");

	/** The world's clock stands still under {@code /tick freeze}, and a limit counted by it would then never open again. */
	@Test
	void theLimitsOnPacketsAreCountedInTheServersTicks() throws IOException {
		for (String file : new String[] {"content/pack/designer/DesignerAction.java", "content/blueprint/BlueprintImport.java"}) {
			String text = Files.readString(SOURCE.resolve(file));
			assertTrue(text.contains(".getTickCount()"), file);
			assertFalse(text.contains("getGameTime"), file);
		}
	}

	/** A float of the world's clock moves in steps of two ticks after ten days of play, and what it animates jerks. */
	@Test
	void theWorldsClockIsNeverHeldInAFloat() throws IOException {
		Pattern held = Pattern.compile("float \\w+ = [\\w.()]*getGameTime\\(\\)\\s*\\+(?!\\s*\\(double\\))");
		try (Stream<Path> files = Files.walk(SOURCE)) {
			List<String> found = files.filter(file -> file.toString()
				.endsWith(".java"))
				.filter(file -> held.matcher(read(file))
					.find())
				.map(Path::toString)
				.toList();
			assertEquals(List.of(), found);
		}
	}

	/** {@code RenderType.lines()} turns the depth test on again, so the preview has to draw blocked cells with a type of its own. */
	@Test
	void theBankBuildersBlockedCellsAreDrawnThroughTheGround() throws IOException {
		String text = Files.readString(SOURCE.resolve("client/BuildPreview.java"));
		assertFalse(text.contains("disableDepthTest"));
		assertTrue(text.contains("getBuffer(CERenderTypes.LINES_THROUGH)"));
	}

	/** A window that changes size lays the designer out again: the run's settings go on, and so does its voice, which only they can end. */
	@Test
	void aTestRunIsHandedOnWhenTheScreenIsLaidOutAgain() throws IOException {
		assertTrue(Files.readString(SOURCE.resolve("client/designer/BenchtopDesignerScreen.java"))
			.contains("view.width, run);"));
		assertTrue(Files.readString(SOURCE.resolve("client/designer/DesignerRunControls.java"))
			.contains("voice = before.voice;"));
	}

	private static String read(Path file) {
		try {
			return Files.readString(file);
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	/** Runs are pinned by the designer's position, which another world or dimension has too. */
	@Test
	void pinnedRunsAreForgottenWithTheirWorld() throws IOException {
		String text = Files.readString(SOURCE.resolve("CreateEnginesClient.java"));
		int from = text.indexOf("private static void forgetWorld()");
		assertTrue(from >= 0 && text.substring(from, text.indexOf('}', from))
			.contains("DesignerDyno.clear()"));
	}
}
