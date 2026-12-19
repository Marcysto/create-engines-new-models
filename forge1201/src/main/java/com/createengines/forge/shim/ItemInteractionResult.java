package com.createengines.forge.shim;

import java.util.function.Supplier;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

/**
 * 1.20.5's answer to using a held item on a block, and the order it asks in. 1.20.1 has one {@code use} method;
 * {@code port.py} gives each block that has the two newer methods a {@code use} that calls {@link #resolve}.
 */
public enum ItemInteractionResult {
	SUCCESS(InteractionResult.SUCCESS),
	CONSUME(InteractionResult.CONSUME),
	CONSUME_PARTIAL(InteractionResult.CONSUME_PARTIAL),
	/** Ask the block without an item next. */
	PASS_TO_DEFAULT_BLOCK_INTERACTION(InteractionResult.PASS),
	/** Do not; let the item be used. */
	SKIP_DEFAULT_BLOCK_INTERACTION(InteractionResult.PASS),
	FAIL(InteractionResult.FAIL);

	private final InteractionResult result;

	ItemInteractionResult(InteractionResult result) {
		this.result = result;
	}

	public InteractionResult result() {
		return result;
	}

	public boolean consumesAction() {
		return result.consumesAction();
	}

	public static ItemInteractionResult sidedSuccess(boolean clientSide) {
		return clientSide ? SUCCESS : CONSUME;
	}

	public static InteractionResult resolve(InteractionHand hand, ItemInteractionResult withItem, Supplier<InteractionResult> withoutItem) {
		if (withItem.consumesAction())
			return withItem.result;
		if (withItem == PASS_TO_DEFAULT_BLOCK_INTERACTION && hand == InteractionHand.MAIN_HAND)
			return withoutItem.get();
		return withItem.result;
	}
}
