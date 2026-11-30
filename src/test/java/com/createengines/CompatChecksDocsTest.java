package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.createengines.smoke.CompatCatalog;

/**
 * The list of compatibility checks (src/smoke/compat-checks.txt) agrees with the page made from it and with the tests that
 * report on it. Regenerate the page with {@code COMPAT_DOCS_REGEN=1}.
 */
class CompatChecksDocsTest {

	private static final Path PAGE = Path.of("docs/COMPAT-CHECKS.md");

	private static CompatCatalog catalog() throws IOException {
		return CompatCatalog.read(Path.of("src/smoke/compat-checks.txt"));
	}

	@Test
	void thePageIsTheOneTheListMakes() throws IOException {
		String made = catalog().markdown();
		if ("1".equals(System.getenv("COMPAT_DOCS_REGEN")))
			Files.writeString(PAGE, made, StandardCharsets.UTF_8);
		assertEquals(made, Files.readString(PAGE, StandardCharsets.UTF_8)
			.replace("\r\n", "\n"), "docs/COMPAT-CHECKS.md is generated: run this test with COMPAT_DOCS_REGEN=1");
	}

	@Test
	void everyTestedCheckIsNamedByATest() throws IOException {
		StringBuilder tests = new StringBuilder();
		try (Stream<Path> files = Files.list(Path.of("src/main/java/com/createengines/gametest"))) {
			for (Path file : files.toList())
				tests.append(Files.readString(file, StandardCharsets.UTF_8));
		}
		List<String> unnamed = new ArrayList<>();
		for (var check : catalog().all()) {
			if (check.tested() && !tests.toString()
				.contains('"' + check.id() + '"'))
				unnamed.add(check.id());
		}
		assertEquals(List.of(), unnamed, "a listed check no GameTest reports can never pass");
	}
}
