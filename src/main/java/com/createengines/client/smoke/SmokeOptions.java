package com.createengines.client.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The client options every unattended smoke run sets before it makes its world. */
public final class SmokeOptions {

	private SmokeOptions() {
	}

	/**
	 * Keeps the game running without focus, turns the tutorial off and lets no toast up. A toast that comes up after the
	 * churn's resource reload draws glyphs for the first time and has crashed the client in vanilla's font code ("Image is
	 * not allocated"), in a different compatibility row each time: a tutorial toast, and later a recipe toast. Nothing the
	 * audits judge is in a toast (the advancement sting is the server's packet).
	 */
	public static void apply(Minecraft minecraft) {
		minecraft.options.pauseOnLostFocus = false;
		minecraft.options.tutorialStep = TutorialSteps.NONE;
		minecraft.getTutorial()
			.setStep(TutorialSteps.NONE);
		NeoForge.EVENT_BUS.addListener((ToastAddEvent event) -> event.setCanceled(true));
	}
}
