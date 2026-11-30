package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The Power Grid row's own ignore list covers its one note that it has no native solver, and nothing wider. */
class PowerGridLogAllowlistTest {

	private static final String LOGGER = "[30Nov2026 01:42:32.218] [modloading-worker-0/ERROR] [org.patryk3211.powergrid.PowerGrid/]: ";
	private static final String NO_NATIVE = LOGGER + "Native backend failed to load. Accelerated solver will not be available!";

	private static List<LogScanner.Finding> scan(String list, String... lines) throws IOException {
		return new LogScanner()
			.configure(Files.readString(Path.of("src/smoke/" + list), StandardCharsets.UTF_8))
			.scan(List.of(lines));
	}

	@Test
	void theMissingNativeLibraryIsIgnoredWithItsTrace() throws IOException {
		assertTrue(scan("log-allowlist-powergrid.txt", NO_NATIVE,
			"java.lang.UnsatisfiedLinkError: no powergridNative7 in java.library.path: C:\\Windows",
			"\tat java.base/java.lang.ClassLoader.loadLibrary(ClassLoader.java:2458)")
			.isEmpty());
	}

	@Test
	void anyOtherErrorStillFails() throws IOException {
		for (String line : new String[] {LOGGER + "Circuit solver failed", NO_NATIVE + " create_engines",
			"[12:00:00] [Server thread/ERROR] [create_engines/]: Native backend failed to load. Accelerated solver will not be available!",
			"[12:00:00] [modloading-sync-worker/ERROR] [net.neoforged.fml.ModContainer/LOADING]: Caught exception during event"})
			assertFalse(scan("log-allowlist-powergrid.txt", line).isEmpty(), line);
	}

	@Test
	void theSharedListDoesNotIgnoreIt() throws IOException {
		assertFalse(scan("log-allowlist.txt", NO_NATIVE).isEmpty());
	}
}
