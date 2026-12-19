package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The simulation uses {@code StrictMath} for pow, exp, log and the trigonometric functions. {@code Math} may use a CPU
 * intrinsic whose last digit differs between machines, and the engine amplifies a last-digit difference into a visible one
 * (one balance-sweep cell flipped between a developer's machine and CI).
 */
class StrictMathRuleTest {

	private static final Pattern LOOSE = Pattern.compile(
		"(?<![A-Za-z.])Math\\.(pow|exp|log|log10|log1p|expm1|sin|cos|tan|asin|acos|atan|atan2|sinh|cosh|tanh|cbrt|hypot)\\(");

	@Test
	void simUsesStrictMathForTranscendentals() throws IOException {
		List<String> found = new ArrayList<>();
		try (var files = Files.walk(Path.of("").toAbsolutePath().resolve("sim/src/main/java"))) {
			for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
				List<String> lines = Files.readAllLines(file);
				for (int i = 0; i < lines.size(); i++)
					if (LOOSE.matcher(lines.get(i)).find())
						found.add(file.getFileName() + ":" + (i + 1));
			}
		}
		assertTrue(found.isEmpty(), "use StrictMath in sim/: " + found);
	}
}
