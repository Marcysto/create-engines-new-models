package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * A recipe viewer row copies its configuration's jars into the game's mods folder. A library that is not a mod there
 * makes NeoForge stop on its loading warnings screen, which an unattended run cannot pass: the JEI row waited 25
 * minutes on it. So a viewer comes as its own jar and nothing it depends on.
 */
class ViewerRowJarsTest {
	@Test
	void aRecipeViewerBringsNoLibraryJarsIntoTheModsFolder() throws IOException {
		String build = Files.readString(Path.of("build.gradle"));
		for (String configuration : List.of("jeiRuntime", "emiRuntime")) {
			Matcher dependency = Pattern.compile("(?m)^\\s*" + configuration + "\\(\"[^\"]+\"\\)(.*)$")
				.matcher(build);
			int declared = 0;
			while (dependency.find()) {
				declared++;
				assertTrue(dependency.group(1)
					.contains("transitive = false"), configuration + " must be declared with { transitive = false }");
			}
			assertEquals(1, declared, configuration + " dependencies in build.gradle");
		}
	}
}
