package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.api.EngineMilestoneEvent;
import com.createengines.api.EngineStateChangeEvent;
import com.createengines.content.pack.DesignLevel;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackRules.Role;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A design whose blocks are changed after they are placed, as on the bench: a block entity has to go with its block, or the
 * pack rules read the block that used to be there.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackDesignLevelGameTests {

	private static BlockPos at(BlockPos cell) {
		return PackedEngine.CORNER.offset(cell);
	}

	/** Places a block as a player editing a design does, then lets every block settle against its neighbours. */
	private static void place(SchematicLevel design, List<BlockPos> blocks, BlockPos cell, BlockState state) {
		design.setBlock(at(cell), state, Block.UPDATE_ALL);
		design.getBlockEntity(at(cell));
		if (!blocks.contains(at(cell)))
			blocks.add(at(cell));
		for (BlockPos pos : blocks) {
			BlockState old = design.getBlockState(pos);
			BlockState settled = Block.updateFromNeighbourShapes(old, design, pos);
			if (settled != old)
				design.setBlock(pos, settled, Block.UPDATE_ALL);
		}
	}

	@GameTest(template = "empty", batch = "pack-design-level")
	public static void aBlockPutWhereAnotherWasHasItsOwnBlockEntity(GameTestHelper helper) {
		SchematicLevel design = new DesignLevel(PackedEngine.CORNER, helper.getLevel());
		BlockPos cell = at(new BlockPos(1, 1, 1));
		design.setBlock(cell, AllBlocks.MECHANICAL_PUMP.getDefaultState(), Block.UPDATE_ALL);
		helper.assertTrue(design.getBlockEntity(cell) instanceof PumpBlockEntity, "A pump has its block entity");
		design.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		helper.assertTrue(design.getBlockEntity(cell) == null, "and loses it when it is taken out: " + design.getBlockEntity(cell));
		design.setBlock(cell, AllBlocks.FLUID_TANK.getDefaultState(), Block.UPDATE_ALL);
		helper.assertTrue(design.getBlockEntity(cell) instanceof FluidTankBlockEntity,
			"A tank in the pump's cell is a tank: " + design.getBlockEntity(cell));
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-design-level")
	public static void aTankPutWhereAPumpWasIsOnTheFluidLine(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		SchematicLevel design = new DesignLevel(PackedEngine.CORNER, helper.getLevel());
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos cell : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(7, 6, 6))) {
			BlockState state = helper.getBlockState(cell);
			if (!state.isAir() && !state.is(Blocks.BARRIER) && !cell.equals(TestEngine.MOTOR))
				place(design, blocks, cell.immutable(), state);
		}
		BlockPos pipe = TestEngine.HEAD.above();
		BlockPos tank = pipe.east();
		place(design, blocks, tank, AllBlocks.MECHANICAL_PUMP.getDefaultState());
		place(design, blocks, tank, Blocks.AIR.defaultBlockState());
		place(design, blocks, pipe, AllBlocks.FLUID_PIPE.getDefaultState());
		place(design, blocks, tank, AllBlocks.FLUID_TANK.getDefaultState());
		place(design, blocks, tank.east(), AllBlocks.FLUID_TANK.getDefaultState());

		PackRules.Result result = PackRules.check(design, blocks);
		helper.assertTrue(result.accepted(), "Nothing here is loose: " + result.reason() + " " + result.offenders());
		helper.assertTrue(result.roles()
			.get(at(tank.east())) == Role.FLUID, "The far end of the tank is on the fluid line");
		helper.succeed();
	}

	/**
	 * The public events are about engines that stand in the world. A pack's own engine runs in a design level, which has no
	 * server and whose positions mean nothing outside it, so no addon's or script's listener is told of it.
	 */
	@GameTest(template = "empty", batch = "pack-design-level", timeoutTicks = 600)
	public static void aPacksOwnEngineIsNotReportedToListeners(GameTestHelper helper) {
		PackedDesign design = PackedEngineGameTests.design(helper);
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), design, PackSize.HALF);
		helper.assertTrue(pack != null, "The design should start");
		List<Event> heard = new ArrayList<>();
		// Lambdas, not method references: the bus reads which event each one wants from its parameter
		Consumer<EngineStateChangeEvent> onChange = event -> heard.add(event);
		Consumer<EngineMilestoneEvent> onMilestone = event -> heard.add(event);
		NeoForge.EVENT_BUS.addListener(onChange);
		NeoForge.EVENT_BUS.addListener(onMilestone);
		try {
			// Ticked by hand, so nothing but this pack can post in between
			for (int i = 0; i < 400; i++)
				pack.tick();
		} finally {
			NeoForge.EVENT_BUS.unregister(onChange);
			NeoForge.EVENT_BUS.unregister(onMilestone);
		}
		helper.assertTrue(pack.summary() != null && pack.summary()
			.state() == EngineState.RUNNING, "The pack should run, or this checks nothing: " + pack.summary());
		helper.assertTrue(heard.isEmpty(), "A listener was told of a pack's own engine " + heard.size() + " times");
		helper.succeed();
	}

	/** A pack that is broken leaves nothing of its level in Create's table of rotation networks, which is kept for the whole session. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aPackThatIsGoneIsForgottenByCreate(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackedEngineGameTests.design(helper), PackSize.HALF);
		helper.runAtTickTime(60, () -> {
			var level = pack.engine()
				.level();
			helper.assertTrue(networks().containsKey(level), "A pack at work has a network of its own");
			helper.getLevel()
				.removeBlock(pack.getBlockPos(), false);
			helper.assertTrue(!networks().containsKey(level), "and takes it along when it goes");
			helper.succeed();
		});
	}

	private static java.util.Map<?, ?> networks() {
		try {
			var table = com.simibubi.create.content.kinetics.TorquePropagator.class.getDeclaredField("networks");
			table.setAccessible(true);
			return (java.util.Map<?, ?>) table.get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
