package com.createengines.gametest;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import com.createengines.CreateEngines;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Every block that points some way turns and mirrors with what it is part of: a schematic, a structure block and a contraption
 * that stops at a right angle all ask the block to turn itself, and one that does not answer stays facing the old way.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlockTurnGameTests {

	private static final List<Property<Direction>> FACINGS = List.of(BlockStateProperties.FACING,
		BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.FACING_HOPPER);
	private static final List<Property<Axis>> AXES = List.of(BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_AXIS);
	private static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST,
		BlockStateProperties.EAST, Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST);

	@GameTest(template = "empty")
	public static void everyBlockThatPointsSomeWayTurnsWithWhatItIsPartOf(GameTestHelper helper) {
		TreeSet<String> stuck = new TreeSet<>();
		int seen = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			String id = BuiltInRegistries.BLOCK.getKey(block)
				.toString();
			if (!id.startsWith(CreateEngines.MOD_ID + ":"))
				continue;
			BlockState base = block.defaultBlockState();
			for (Property<Direction> facing : FACINGS)
				if (base.hasProperty(facing)) {
					seen++;
					checkFacing(id, base, facing, stuck);
				}
			for (Property<Axis> axis : AXES)
				if (base.hasProperty(axis)) {
					seen++;
					for (Axis way : axis.getPossibleValues())
						if (base.setValue(axis, way)
							.rotate(Rotation.CLOCKWISE_90)
							.getValue(axis) != turned(way))
							stuck.add(id + " axis " + way);
				}
			if (SIDES.values()
				.stream()
				.allMatch(base::hasProperty)) {
				seen++;
				checkSides(id, base, stuck);
			}
		}
		helper.assertTrue(seen > 40, "only " + seen + " blocks that point some way were found");
		helper.assertTrue(stuck.isEmpty(), "blocks that do not turn: " + stuck);
		helper.succeed();
	}

	private static Axis turned(Axis axis) {
		return axis == Axis.X ? Axis.Z : axis == Axis.Z ? Axis.X : Axis.Y;
	}

	private static void checkFacing(String id, BlockState base, Property<Direction> facing, TreeSet<String> stuck) {
		for (Direction way : facing.getPossibleValues()) {
			BlockState state = base.setValue(facing, way);
			if (state.rotate(Rotation.CLOCKWISE_90)
				.getValue(facing) != Rotation.CLOCKWISE_90.rotate(way))
				stuck.add(id + " facing " + way);
			for (Mirror mirror : Mirror.values())
				if (state.mirror(mirror)
					.getValue(facing) != mirror.mirror(way))
					stuck.add(id + " facing " + way + " in the mirror " + mirror);
		}
	}

	private static boolean onlyOn(BlockState state, Direction way) {
		return SIDES.entrySet()
			.stream()
			.allMatch(side -> state.getValue(side.getValue()) == (side.getKey() == way));
	}

	/** A block with a connection on one side only has it on the next side round after a quarter turn, and across after a mirror. */
	private static void checkSides(String id, BlockState base, TreeSet<String> stuck) {
		for (Direction way : SIDES.keySet()) {
			BlockState state = base;
			for (Direction side : SIDES.keySet())
				state = state.setValue(SIDES.get(side), side == way);
			if (!onlyOn(state.rotate(Rotation.CLOCKWISE_90), way.getClockWise()))
				stuck.add(id + " connected " + way);
			for (Mirror mirror : Mirror.values())
				if (!onlyOn(state.mirror(mirror), mirror.mirror(way)))
					stuck.add(id + " connected " + way + " in the mirror " + mirror);
		}
	}
}
