package com.createengines.forge.shim;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 1.21's {@code BlockState.useItemOn} and {@code useWithoutItem}, which the GameTests call to ask a block one of its two
 * uses alone. 1.20.1 has only {@code use}, which asks both in turn; port.py gives each of the mod's blocks the two methods
 * (protected, as on 1.21), so this asks the one named, as 1.21 does, at the hit's position. A block without the method (not
 * the mod's) answers as 1.21's default does.
 */
public final class GameTestUse {

	private GameTestUse() {
	}

	public static ItemInteractionResult itemOn(BlockState state, ItemStack stack, Level level, Player player, InteractionHand hand,
			BlockHitResult hit) {
		Method method = find(state.getBlock()
			.getClass(), "useItemOn", ItemStack.class, BlockState.class, Level.class, BlockPos.class, Player.class,
			InteractionHand.class, BlockHitResult.class);
		if (method == null)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		return (ItemInteractionResult) call(method, state.getBlock(), stack, state, level, hit.getBlockPos(), player, hand, hit);
	}

	public static InteractionResult withoutItem(BlockState state, Level level, Player player, BlockHitResult hit) {
		Method method = find(state.getBlock()
			.getClass(), "useWithoutItem", BlockState.class, Level.class, BlockPos.class, Player.class, BlockHitResult.class);
		if (method == null)
			return InteractionResult.PASS;
		return (InteractionResult) call(method, state.getBlock(), state, level, hit.getBlockPos(), player, hit);
	}

	private static Method find(Class<?> type, String name, Class<?>... parameters) {
		for (Class<?> at = type; at != null && at != Block.class; at = at.getSuperclass()) {
			try {
				Method method = at.getDeclaredMethod(name, parameters);
				method.setAccessible(true);
				return method;
			} catch (NoSuchMethodException e) {
				// asked of the parent next
			}
		}
		return null;
	}

	private static Object call(Method method, Object block, Object... arguments) {
		try {
			return method.invoke(block, arguments);
		} catch (InvocationTargetException e) {
			if (e.getCause() instanceof RuntimeException runtime)
				throw runtime;
			if (e.getCause() instanceof Error error)
				throw error;
			throw new IllegalStateException(e.getCause());
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}
}
