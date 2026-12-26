package com.createengines.client.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;

/** The client options every unattended smoke run sets before it makes its world. */
public final class SmokeOptions {

	private SmokeOptions() {
	}

	/** Keeps the game running without focus and turns the tutorial off, so none of its toasts lies over a picture. */
	public static void apply(Minecraft minecraft) {
		minecraft.options.pauseOnLostFocus = false;
		minecraft.options.tutorialStep = TutorialSteps.NONE;
		minecraft.getTutorial()
			.setStep(TutorialSteps.NONE);
	}
}
