package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.BlueprintSchematic;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.engine.blueprint.BlueprintCodec;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Writing a blueprint out as a Create schematic file: what happens when the names it would use are all taken. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlueprintSchematicGameTests {

	@GameTest(template = "empty_large")
	public static void aSchematicWriteWithEveryCopyNameTakenIsRefusedAndOverwritesNothing(GameTestHelper helper) throws Exception {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		Blueprint blueprint = BlueprintCodec.decode(recorded.text());
		Path dir = Files.createTempDirectory("ce-schematic-full");
		try {
			String first = BlueprintSchematic.write(blueprint, dir);
			if (first == null || !first.endsWith(".nbt"))
				helper.fail("the first write gave " + first);
			String base = first.substring(0, first.length() - ".nbt".length());
			byte[] sentinel = {1, 2, 3};
			Files.write(dir.resolve(first), sentinel);
			for (int copy = 2; copy < 1000; copy++)
				Files.write(dir.resolve(base + "_" + copy + ".nbt"), sentinel);
			if (BlueprintSchematic.write(blueprint, dir) != null)
				helper.fail("a write went ahead with every name taken");
			if (!Arrays.equals(sentinel, Files.readAllBytes(dir.resolve(first))))
				helper.fail(first + " was overwritten");
			for (int copy = 2; copy < 1000; copy++)
				if (!Arrays.equals(sentinel, Files.readAllBytes(dir.resolve(base + "_" + copy + ".nbt"))))
					helper.fail(base + "_" + copy + ".nbt was overwritten");
		} finally {
			try (var files = Files.list(dir)) {
				for (var file : files.toList())
					Files.deleteIfExists(file);
			}
			Files.deleteIfExists(dir);
		}
		helper.succeed();
	}
}
