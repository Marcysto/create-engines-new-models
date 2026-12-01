package com.createengines.content.cylinder;

import java.util.function.BiConsumer;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.engine.CrankGeometry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Where a cylinder sits against its crank. A straight cylinder is on a face of the throw and bored away from it. An
 * offset one, as in a V, stands one block along its bore and one block to a side across the crank, diagonal to the
 * throw, and stays upright: its bore points the same way as a straight one's would.
 * <p>
 * Which throw an offset cylinder belongs to is read from the world, not stored, so a turned or mirrored build needs
 * nothing worked out again. It has to be the one crank beside that place: with a crank on both sides it takes neither.
 */
public final class CylinderSeat {

	private CylinderSeat() {
	}

	/**
	 * The crankshaft block the cylinder at {@code pos} sits on, throw or plain journal; null when it is offset and not
	 * diagonal to exactly one. A straight cylinder answers with the place behind it, whatever is there.
	 *
	 * @param world the block state at a position, air for one that may not be looked at
	 */
	public static @Nullable BlockPos crankPos(Function<BlockPos, BlockState> world, BlockPos pos, BlockState state) {
		Direction bore = state.getValue(CylinderBlock.FACING);
		BlockPos behind = pos.relative(bore.getOpposite());
		if (!state.getValue(CylinderBlock.OFFSET))
			return behind;
		return offsetCrank(world, pos, bore);
	}

	/** As above in a world: a place in a chunk that is not loaded counts as empty, and looking never loads it. */
	public static @Nullable BlockPos crankPos(Level level, BlockPos pos, BlockState state) {
		return crankPos(at -> level.isLoaded(at) ? level.getBlockState(at) : Blocks.AIR.defaultBlockState(), pos, state);
	}

	/** Whether {@code state} is a cylinder that sits straight on the face {@code side} of the crank beside it. */
	public static boolean straight(BlockState state, Direction side) {
		return state.getBlock() instanceof CylinderBlock && state.getValue(CylinderBlock.FACING) == side
			&& !state.getValue(CylinderBlock.OFFSET);
	}

	/**
	 * Every offset cylinder of the crankshaft block at {@code crank}, which runs along {@code axis}: its bore and its
	 * place, in a fixed order.
	 */
	public static void forEachOffset(Function<BlockPos, BlockState> world, BlockPos crank, Axis axis,
									 BiConsumer<Direction, BlockPos> found) {
		for (Direction bore : Direction.values()) {
			if (bore.getAxis() == axis)
				continue;
			for (Direction side : Direction.values()) {
				if (side.getAxis() == axis || side.getAxis() == bore.getAxis())
					continue;
				BlockPos pos = crank.relative(bore)
					.relative(side);
				BlockState state = world.apply(pos);
				if (state.getBlock() instanceof CylinderBlock && state.getValue(CylinderBlock.OFFSET)
					&& state.getValue(CylinderBlock.FACING) == bore && crank.equals(offsetCrank(world, pos, bore)))
					found.accept(bore, pos);
			}
		}
	}

	/** The crank angle at which the piston is at top dead centre, for a cylinder on the throw at {@code crank}. */
	public static double topDeadCentre(Axis axis, double throwAngle, BlockPos crank, BlockPos pos, BlockState state) {
		return state.getValue(CylinderBlock.OFFSET) ? CrankGeometry.topDeadCentreAngle(axis, throwAngle, bank(crank, pos))
			: CrankGeometry.topDeadCentreAngle(axis, throwAngle, state.getValue(CylinderBlock.FACING));
	}

	/** The one crankshaft that an upright cylinder at {@code pos}, bored along {@code bore}, would stand diagonal to. */
	public static @Nullable BlockPos offsetCrank(Function<BlockPos, BlockState> world, BlockPos pos, Direction bore) {
		BlockPos found = null;
		for (Direction side : Direction.values()) {
			if (side.getAxis() == bore.getAxis())
				continue;
			BlockPos candidate = pos.relative(bore.getOpposite())
				.relative(side.getOpposite());
			BlockState crank = world.apply(candidate);
			if (!(crank.getBlock() instanceof CrankshaftBlock) || !across(crank.getValue(BlockStateProperties.AXIS), bore, side))
				continue;
			if (found != null)
				return null;
			found = candidate;
		}
		return found;
	}

	/** Whether a crank along {@code axis} has both the bore and the side step across it. */
	private static boolean across(Axis axis, Direction bore, Direction side) {
		return axis != bore.getAxis() && axis != side.getAxis();
	}

	/**
	 * The way from the crank to the cylinder, as a unit vector: along the bore for a straight cylinder, half way between
	 * the bore and the side for an offset one. A piston is at top dead centre when the crank pin points this way.
	 */
	public static Vector3f bank(BlockPos crank, BlockPos cylinder) {
		return new Vector3f(cylinder.getX() - crank.getX(), cylinder.getY() - crank.getY(), cylinder.getZ() - crank.getZ())
			.normalize();
	}
}
