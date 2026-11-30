package com.createengines.client.smoke;

import java.util.stream.Collectors;

import com.createengines.smoke.SmokeReport;

import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.client.gui.LoadingErrorScreen;

/**
 * NeoForge puts its loading warnings screen in front of the title screen and waits for a click. No one is there to give
 * it in an unattended run, so {@link SmokeAudit} fails at once and names the warnings instead of waiting out its time
 * limit.
 */
final class LoadWarningCheck {
	private LoadWarningCheck() {
	}

	/** True, with the failure written to the report, when the game is waiting on that screen. */
	static boolean failed(Screen screen, SmokeReport report) {
		if (!(screen instanceof LoadingErrorScreen))
			return false;
		report.fail("run", "the game stopped on NeoForge's loading warnings screen", ModLoader.getLoadingIssues()
			.stream()
			.map(issue -> issue.translationKey() + " " + issue.translationArgs()
				+ (issue.affectedPath() == null ? "" : " " + issue.affectedPath().getFileName()))
			.collect(Collectors.joining("; ")));
		return true;
	}
}
