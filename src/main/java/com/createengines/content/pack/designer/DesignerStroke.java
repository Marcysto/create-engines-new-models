package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A row drawn on the designer, on the server: one click repeated along a straight line, each cell an ordinary edit, so every block is
 * paid for and behaves as if it had been clicked alone, and the whole row is one step to take back.
 * <p>
 * Where the click has a block under the matching cell it is made there again; where it has not, the block the first click put down
 * is carried on in a straight line. A click that only used what was held (a part fitted, fuel poured) is repeated on standing blocks
 * alone, and one that began on an empty cell fills empty cells alone, so a row never works on what it was not drawn over.
 * Every block a row puts down points the way its first does.
 */
public final class DesignerStroke {

	private DesignerStroke() {
	}

	/**
	 * @param aim the first click
	 * @param to  the cell of the last, on one axis from {@code aim}'s
	 * @return whether anything may have changed
	 */
	public static boolean draw(Player player, ServerLevel world, BlockPos origin, DesignerBuild build, DesignerEditor.Aim aim, BlockPos to,
		int turns, DesignerEditor.Hand hand, Consumer<ItemStack> back) {
		BlockPos start = aim.cell();
		if (!DesignerGrid.holds(start) || !DesignerGrid.holds(to) || !straight(start, to))
			return false;
		int length = start.distManhattan(to);
		Vec3i step = new Vec3i(Integer.signum(to.getX() - start.getX()), Integer.signum(to.getY() - start.getY()),
			Integer.signum(to.getZ() - start.getZ()));
		boolean onBlock = stands(build, start);
		List<BlockPos> before = build.blocks();
		boolean changed = DesignerEditor.apply(player, world, origin, build, DesignerEditor.Op.USE, aim, turns, hand, back);
		BlockPos first = added(before, build.blocks());
		BlockState like = standing(build, first);
		for (int i = 1; i <= length && !hand.get()
			.isEmpty(); i++) {
			BlockPos cell = start.offset(step.multiply(i));
			DesignerEditor.Aim next = null;
			if (stands(build, cell) == onBlock)
				next = new DesignerEditor.Aim(cell, aim.face(), aim.within(), aim.yaw(), aim.pitch());
			else if (onBlock && first != null) {
				BlockPos into = first.offset(step.multiply(i));
				if (DesignerGrid.holds(into) && !stands(build, into))
					next = new DesignerEditor.Aim(into, aim.face(), new Vec3(0.5, 0.5, 0.5), aim.yaw(), aim.pitch());
			}
			if (next != null) {
				List<BlockPos> had = build.blocks();
				changed |= DesignerEditor.apply(player, world, origin, build, DesignerEditor.Op.USE, next, turns, like, hand, back);
				if (like == null)
					like = standing(build, added(had, build.blocks()));
			}
		}
		return changed;
	}

	private static @Nullable BlockState standing(DesignerBuild build, @Nullable BlockPos cell) {
		return cell == null ? null : build.level()
			.getBlockState(DesignerGrid.at(cell));
	}

	private static boolean straight(BlockPos from, BlockPos to) {
		int moved = (from.getX() != to.getX() ? 1 : 0) + (from.getY() != to.getY() ? 1 : 0) + (from.getZ() != to.getZ() ? 1 : 0);
		return moved <= 1;
	}

	private static boolean stands(DesignerBuild build, BlockPos cell) {
		return build.blocks()
			.contains(DesignerGrid.at(cell));
	}

	/** The cell of the one block in {@code after} that was not in {@code before}, or null when there is not exactly one. */
	private static @Nullable BlockPos added(List<BlockPos> before, List<BlockPos> after) {
		List<BlockPos> more = new ArrayList<>(after);
		more.removeAll(before);
		return more.size() == 1 ? DesignerGrid.cellOf(more.get(0)) : null;
	}
}
