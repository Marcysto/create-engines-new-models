package com.createengines.client;

import com.createengines.gametest.TutorialScript;
import com.createengines.gametest.TutorialScript.Step;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * The tutorial video's clicks, made by the player's own game as a person's are: the block place, break and use sounds, the
 * arm's swing and the break particles all come from the client, and a click made on the server would leave them out for the
 * very player who is watching. The steps are timed on the server's ticks, so each click is handed to the client's thread.
 */
final class ShowcaseRunTutorialHands implements TutorialScript.Hands {

	static final ShowcaseRunTutorialHands INSTANCE = new ShowcaseRunTutorialHands();

	private ShowcaseRunTutorialHands() {
	}

	@Override
	public void use(Step step, BlockPos at, BlockHitResult hit) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.execute(() -> {
			LocalPlayer player = minecraft.player;
			if (player == null || minecraft.gameMode == null)
				return;
			InteractionResult result = minecraft.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
			if (result.shouldSwing())
				player.swing(InteractionHand.MAIN_HAND);
		});
	}

	@Override
	public void breakBlock(Step step, BlockPos at) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.execute(() -> {
			LocalPlayer player = minecraft.player;
			if (player == null || minecraft.gameMode == null)
				return;
			// In creative the first hit breaks the block
			if (minecraft.gameMode.startDestroyBlock(at, step.face()))
				player.swing(InteractionHand.MAIN_HAND);
		});
	}

	/** Holds the sneak key, or lets it go: the game tells the server, as it does for a person. */
	static void sneak(boolean held) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.execute(() -> minecraft.options.keyShift.setDown(held));
	}

	/** Shows the hotbar, crosshair and hand, or hides them for a clean look. */
	static void showInterface(boolean shown) {
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.execute(() -> minecraft.options.hideGui = !shown);
	}

	/** A click of the real mouse during a take would place or break something the lesson does not: it does nothing. */
	static void onRealClick(InputEvent.InteractionKeyMappingTriggered event) {
		event.setSwingHand(false);
		event.setCanceled(true);
	}
}
