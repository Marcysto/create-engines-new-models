package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import com.createengines.compat.sable.SableCompat;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * The test engine in a hollow stone hull, put on a Sable structure and held in water, for the tests of mods that keep a
 * hull dry by themselves. Nothing here registers a dry space.
 */
final class SubmergedHull {

	/** Where in the test the engine is built; the hull goes round it. */
	private static final BlockPos ENGINE = new BlockPos(10, 3, 8);

	final ServerLevel level;
	final SableTestSupport.Held held;
	final BlockPos crank;
	final BlockPos cylinder;
	private final PocketTestSupport.Pin pin = new PocketTestSupport.Pin();
	private final List<BlockPos> water = new ArrayList<>();

	/**
	 * @param piped whether the exhaust is led out through the hull's wall on a manifold, in place of an outlet in the room
	 * @param fit   adds the mod's own blocks to the built hull before it moves; it is given the engine's origin
	 */
	SubmergedHull(GameTestHelper helper, boolean piped, BiConsumer<ServerLevel, BlockPos> fit) {
		level = helper.getLevel();
		BlockPos origin = helper.absolutePos(ENGINE);
		TestEngine.build(level, origin, true);
		if (piped)
			leadExhaustOut(helper);
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(8, 6, 5))) {
			int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
			boolean wall = x == -1 || x == 8 || y == -1 || y == 6 || z == -1 || z == 5;
			if (wall && level.getBlockState(pos)
				.isAir())
				level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
		}
		fit.accept(level, origin);
		held = SableTestSupport.assemble(level, origin.offset(-2, -1, -1), origin.offset(8, 6, 5), 200);
		crank = SableTestSupport.find(level, held, CEBlocks.CRANKSHAFT.get());
		cylinder = SableTestSupport.find(level, held, CEBlocks.CYLINDER.get());
		helper.assertTrue(crank != null && cylinder != null, "The engine did not move into the structure: "
			+ SableTestSupport.contents(level, held));
	}

	/** Manifolds from the head westwards through the wall's plane, with the outlet outside the hull. */
	private void leadExhaustOut(GameTestHelper helper) {
		BlockPos head = ENGINE.offset(TestEngine.HEAD);
		helper.setBlock(ENGINE.offset(TestEngine.EXHAUST), Blocks.AIR);
		BlockPos[] pipes = {head.west(), head.west(2), head.west(3)};
		for (BlockPos pipe : pipes)
			helper.setBlock(pipe, EngineRigs.placePipe(helper, CEBlocks.EXHAUST_MANIFOLD.get(), pipe)
				.setValue(ManifoldBlock.CONNECTIONS.get(Direction.EAST), true)
				.setValue(ManifoldBlock.CONNECTIONS.get(Direction.WEST), true));
		helper.setBlock(head.west(4), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST));
	}

	/** Every tick: the structure is held still, and from the tenth the water is round it. */
	void tick(long tick) {
		var structure = SableTestSupport.structureOf(level, held);
		if (structure != null)
			pin.hold(level, structure);
		if (tick == 10)
			flood();
	}

	private void flood() {
		BlockPos a = SableCompat.worldBlockPos(level, held.inPlot());
		BlockPos b = SableCompat.worldBlockPos(level, held.plotMax());
		for (BlockPos pos : BlockPos.betweenClosed(
			new BlockPos(Math.min(a.getX(), b.getX()) - 3, Math.min(a.getY(), b.getY()) - 3, Math.min(a.getZ(), b.getZ()) - 3),
			new BlockPos(Math.max(a.getX(), b.getX()) + 3, Math.max(a.getY(), b.getY()) + 4, Math.max(a.getZ(), b.getZ()) + 3)))
			if (level.getBlockState(pos)
				.isAir()) {
				level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
				water.add(pos.immutable());
			}
	}

	/** Takes the structure and its sea out of the world, so neither is there for the tests that run after. */
	void clear() {
		var structure = SableTestSupport.structureOf(level, held);
		if (structure != null)
			PocketTestSupport.remove(level, structure);
		for (BlockPos pos : water)
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
	}

	void releaseStarter() {
		BlockPos redstone = SableTestSupport.find(level, held, Blocks.REDSTONE_BLOCK);
		if (redstone != null)
			level.setBlock(redstone, Blocks.AIR.defaultBlockState(), 3);
	}

	int faults() {
		return ((CrankshaftBlockEntity) level.getBlockEntity(crank)).controller()
			.layout()
			.cylinders()
			.get(0)
			.faults();
	}

	/** Null while the engine runs dry, and otherwise what is wrong with it. */
	String notRunning() {
		EngineSummary summary = ((CrankshaftBlockEntity) level.getBlockEntity(crank)).summary();
		if (CylinderFault.SUBMERGED.in(faults()))
			return "the engine reads as underwater";
		return summary != null && summary.state() == EngineState.RUNNING ? null
			: "the engine is not running: " + (summary == null ? "no summary" : summary.state());
	}
}
