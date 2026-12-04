package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

/**
 * The size ratchet for the files that grew too long (docs/ROADMAP-3.0.md, "Splitting the giant files"). Each is held to
 * a line cap that only goes down. A file that has been split away must not come back under its old name.
 */
class FileSizeRatchetTest {

	/** Path to the most lines it may have. Zero means the file was split up and is gone. */
	private static final Map<String, Integer> CAPS = new TreeMap<>(Map.ofEntries(
		Map.entry("src/main/java/com/createengines/client/ShowcaseRun.java", 626),
		Map.entry("src/main/java/com/createengines/client/VisualSmokeTest.java", 523),
		Map.entry("src/main/java/com/createengines/content/cylinder/CylinderBlockEntity.java", 728),
		Map.entry("src/main/java/com/createengines/engine/EngineController.java", 756),
		Map.entry("src/main/java/com/createengines/engine/topology/EngineScanner.java", 739),
		Map.entry("src/main/java/com/createengines/gametest/BlueprintGameTests.java", 550),
		Map.entry("src/main/java/com/createengines/gametest/EngineGameTests.java", 768),
		Map.entry("src/main/java/com/createengines/gametest/SmokeAuditGameTests.java", 633),
		Map.entry("src/main/java/com/createengines/gametest/StressGameTests.java", 440),
		Map.entry("src/main/java/com/createengines/ponder/EngineScenes.java", 0),
		Map.entry("src/main/java/com/createengines/registry/CEBlocks.java", 690),
		Map.entry("tools/generate_models.py", 86)));

	@Test
	void noListedFileHasGrown() throws IOException {
		List<String> over = new ArrayList<>();
		for (var cap : CAPS.entrySet()) {
			Path path = Path.of(cap.getKey());
			long lines = 0;
			if (Files.exists(path))
				try (var read = Files.lines(path)) {
					lines = read.count();
				}
			if (lines > cap.getValue())
				over.add(cap.getKey() + " has " + lines + " lines, cap " + cap.getValue());
		}
		assertEquals(List.of(), over, "put new work in a new file split by responsibility; do not raise a cap");
	}
}
