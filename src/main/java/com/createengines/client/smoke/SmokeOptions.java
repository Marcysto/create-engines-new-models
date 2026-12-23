package com.createengines.client.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;

/** The client options every unattended smoke run sets before it makes its world. */
public final class SmokeOptions {

	private SmokeOptions() {
	}

	/**
	 * Keeps the game running without focus and turns the tutorial off. A tutorial toast that comes up after the churn's
	 * resource reload draws glyphs for the first time and has crashed the client in vanilla's font code ("Image is not
	 * allocated"), in a different compatibility row each time.
	 */
	public static void apply(Minecraft minecraft) {
		minecraft.options.pauseOnLostFocus = false;
		minecraft.options.tutorialStep = TutorialSteps.NONE;
		minecraft.getTutorial()
			.setStep(TutorialSteps.NONE);
	}
}
