package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackUnpacker;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 4 (docs/ROADMAP-3.0.md): a fluid store that pipes join to the engine is the pack's tank, and a
 * store of several cells stays one store packed, run and unpacked, with nothing lost. Other mods' blocks are in
 * {@link PackCompatGameTests}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackStoresGameTests {

	/** East of the head: the fuel pipe, and the store beyond it. */
	static final BlockPos PIPE = TestEngine.HEAD.east();
	static final BlockPos STORE = PIPE.east();

	/** The test engine with a dry head, and a pipe from the head's east side. */
	static void dryEngineWithPipe(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, net.minecraft.world.level.block.Blocks.AIR);
		headIn(helper, TestEngine.HEAD).tank()
			.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		BlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			pipe = pipe.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == Direction.Axis.X);
		// Placed without neighbour updates, which would close the end that has nothing to join yet
		helper.getLevel()
			.setBlock(helper.absolutePos(PIPE), pipe, 2 | 16);
	}

	static CylinderHeadBlockEntity headIn(GameTestHelper helper, BlockPos at) {
		return (CylinderHeadBlockEntity) helper.getLevel()
			.getBlockEntity(helper.absolutePos(at));
	}

	static FluidStack diesel(int amount) {
		return new FluidStack(CEFluids.DIESEL.get()
			.getSource(), amount);
	}

	/** Everything that is not air where the test engine and what is built on it stand. */
	static PackedDesign capture(GameTestHelper helper) {
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}

	/** What the designer makes of the design: the role of its first block of the kind {@code state} matches. */
	static PackRules.Role role(PackedEngine pack, PackedDesign design, java.util.function.Predicate<BlockState> state) {
		List<BlockPos> blocks = new ArrayList<>();
		for (PackedDesign.Entry entry : design.entries())
			blocks.add(PackedEngine.CORNER.offset(entry.offset()));
		PackRules.Result result = PackRules.check(pack.level(), blocks);
		for (PackedDesign.Entry entry : design.entries())
			if (state.test(entry.state()))
				return result.roles()
					.get(PackedEngine.CORNER.offset(entry.offset()));
		throw new AssertionError("No such block in the design");
	}

	static PackedEngine start(GameTestHelper helper, PackedDesign design) {
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(new BlockPos(0, 1, 0)), design, PackSize.HALF);
		helper.assertTrue(pack != null, "The design should start");
		return pack;
	}

	/** Every head and tank the design level holds. */
	static <T> T inPack(PackedEngine pack, Class<T> kind) {
		for (var entity : pack.level()
			.getBlockEntities())
			if (kind.isInstance(entity))
				return kind.cast(entity);
		throw new AssertionError("No " + kind.getSimpleName() + " in the pack");
	}

	/** The controller of the tank at {@code at} of the test area, whichever cell that is. */
	private static FluidTankBlockEntity tankAt(GameTestHelper helper, BlockPos at) {
		FluidTankBlockEntity cell = (FluidTankBlockEntity) helper.getLevel()
			.getBlockEntity(helper.absolutePos(at));
		return cell.getControllerBE();
	}

	@GameTest(template = "empty", batch = "pack-stores", timeoutTicks = 100)
	public static void aTankPipedToTheHeadFeedsThePack(GameTestHelper helper) {
		dryEngineWithPipe(helper);
		helper.setBlock(STORE, AllBlocks.FLUID_TANK.getDefaultState());
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(tankAt(helper, STORE).getTankInventory()
				.fill(diesel(4000), FluidAction.EXECUTE) == 4000, "The tank takes the fuel");
			PackedDesign design = capture(helper);
			PackedEngine pack = start(helper, design);
			helper.assertTrue(role(pack, design, AllBlocks.FLUID_TANK::has) == PackRules.Role.FLUID, "The tank is on the fluid line");
			FluidTankBlockEntity store = inPack(pack, FluidTankBlockEntity.class);
			for (int i = 0; i < 400; i++)
				pack.tick();
			helper.assertTrue(pack.summary() != null && pack.summary()
				.state() == EngineState.RUNNING, "The engine runs on the tank's fuel: " + pack.summary());
			int left = store.getControllerBE()
				.getTankInventory()
				.getFluidAmount();
			helper.assertTrue(left < 4000 && left > 0, "The fuel came out of the tank, which has " + left + " left");
			helper.assertTrue(inPack(pack, CylinderHeadBlockEntity.class).tank()
				.getFluidAmount() > 0, "and into the head");
			helper.assertTrue(pack.fluids()
				.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 0, "Water never goes into the fuel tank");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-stores", timeoutTicks = 100)
	public static void anEmptyStoreIsFilledWithFuelOnlyOnceTheHeadIsFull(GameTestHelper helper) {
		dryEngineWithPipe(helper);
		helper.setBlock(STORE, AllBlocks.FLUID_TANK.getDefaultState());
		helper.runAfterDelay(5, () -> {
			PackedEngine pack = start(helper, capture(helper));
			helper.assertTrue(pack.fluids()
				.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 0, "An empty store takes no water");
			int head = inPack(pack, CylinderHeadBlockEntity.class).tank()
				.getCapacity();
			int taken = pack.fluids()
				.fill(diesel(head + 500), FluidAction.EXECUTE);
			taken += pack.fluids()
				.fill(diesel(head + 500 - taken), FluidAction.EXECUTE);
			helper.assertTrue(taken == head + 500, "The inlet takes a head and more, took " + taken);
			helper.assertTrue(inPack(pack, FluidTankBlockEntity.class).getControllerBE()
				.getTankInventory()
				.getFluidAmount() == 500, "What the head had no room for is in the store");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", batch = "pack-stores", timeoutTicks = 100)
	public static void aTankThatOnlyTouchesTheEngineIsNotItsFuel(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, net.minecraft.world.level.block.Blocks.AIR);
		headIn(helper, TestEngine.HEAD).tank()
			.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		helper.setBlock(PIPE, AllBlocks.FLUID_TANK.getDefaultState());
		helper.runAfterDelay(5, () -> {
			tankAt(helper, PIPE).getTankInventory()
				.fill(diesel(4000), FluidAction.EXECUTE);
			PackedEngine pack = start(helper, capture(helper));
			for (int i = 0; i < 40; i++)
				pack.tick();
			helper.assertTrue(inPack(pack, FluidTankBlockEntity.class).getTankInventory()
				.getFluidAmount() == 4000, "No pipe, so nothing leaves the tank");
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-stores", timeoutTicks = 400)
	public static void aTankOfTwoCellsIsStillOneAfterRunningAndUnpacking(GameTestHelper helper) {
		dryEngineWithPipe(helper);
		helper.setBlock(STORE, AllBlocks.FLUID_TANK.getDefaultState());
		helper.setBlock(STORE.above(), AllBlocks.FLUID_TANK.getDefaultState());
		helper.runAfterDelay(10, () -> {
			FluidTankBlockEntity built = tankAt(helper, STORE.above());
			helper.assertTrue(built.getBlockPos()
				.equals(helper.absolutePos(STORE)), "The two cells make one tank");
			built.getTankInventory()
				.fill(diesel(12000), FluidAction.EXECUTE);
			PackedDesign design = capture(helper);
			PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, design, PackSize.HALF);
			helper.runAfterDelay(100, () -> {
				PackedDesign ran = pack.currentDesign();
				PackUnpacker.Result result = PackUnpacker.unpack(helper.makeMockPlayer(GameType.SURVIVAL), helper.getLevel(),
					pack.getBlockPos());
				helper.assertTrue(result.status() == PackUnpacker.Status.UNPACKED, "It unpacks: " + result);
				BlockPos bottom = null;
				BlockPos top = null;
				for (PackedDesign.Entry entry : ran.entries())
					if (AllBlocks.FLUID_TANK.has(entry.state())) {
						BlockPos at = PackUnpackGameTests.PACK.offset(entry.offset());
						if (bottom == null || at.getY() < bottom.getY()) {
							top = bottom;
							bottom = at;
						} else
							top = at;
					}
				helper.assertTrue(bottom != null && top != null, "Both cells were in the design");
				FluidTankBlockEntity whole = tankAt(helper, top);
				helper.assertTrue(whole.getBlockPos()
					.equals(helper.absolutePos(bottom)), "The top cell's tank is the bottom one where it stands now: "
						+ whole.getBlockPos());
				int left = whole.getTankInventory()
					.getFluidAmount();
				int head = headIn(helper, PackUnpackGameTests.PACK.offset(headOffset(ran))).tank()
					.getFluidAmount();
				helper.assertTrue(left > 0 && head > 0 && left + head <= 12000 && left + head > 11000,
					"The fuel is all there but what was burnt: " + left + " in the tank, " + head + " in the head");
				helper.succeed();
			});
		});
	}

	/** What a client draws of a pack's tank follows the tank: with the chunk, and in the updates after it. */
	@GameTest(template = "empty_large", batch = "pack-stores", timeoutTicks = 400)
	public static void theDrawnTankShowsWhatThePackHolds(GameTestHelper helper) {
		dryEngineWithPipe(helper);
		helper.setBlock(STORE, AllBlocks.FLUID_TANK.getDefaultState());
		helper.runAfterDelay(5, () -> {
			tankAt(helper, STORE).getTankInventory()
				.fill(diesel(8000), FluidAction.EXECUTE);
			PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, capture(helper), PackSize.HALF);
			helper.runAfterDelay(30, () -> {
				var registries = helper.getLevel()
					.registryAccess();
				// What a client makes of what it is sent
				PackedEngineBlockEntity client = new PackedEngineBlockEntity(pack.getType(), pack.getBlockPos(), pack.getBlockState());
				client.setLevel(helper.getLevel());
				client.handleUpdateTag(pack.getUpdateTag(registries), registries);
				FluidTankBlockEntity held = inPack(pack.engine(), FluidTankBlockEntity.class);
				assertDrawn(helper, client, held);
				held.getTankInventory()
					.drain(held.getTankInventory()
						.getFluidAmount() / 2, FluidAction.EXECUTE);
				helper.runAfterDelay(11, () -> {
					client.handleUpdateTag(pack.getUpdatePacket()
						.getTag(), registries);
					assertDrawn(helper, client, held);
					helper.succeed();
				});
			});
		});
	}

	/** The tank {@code client} draws holds what {@code held}, the pack's own, does, and its level is on its way there. */
	private static void assertDrawn(GameTestHelper helper, PackedEngineBlockEntity client, FluidTankBlockEntity held) {
		FluidTankBlockEntity drawn = null;
		for (var entity : client.view()
			.level()
			.getBlockEntities())
			if (entity instanceof FluidTankBlockEntity tank)
				drawn = tank;
		helper.assertTrue(drawn != null, "The tank is drawn");
		int shown = drawn.getTankInventory()
			.getFluidAmount();
		int there = held.getTankInventory()
			.getFluidAmount();
		helper.assertTrue(Math.abs(shown - there) <= 80, "The drawn tank shows " + shown + ", the pack's holds " + there);
		helper.assertTrue(Math.abs(drawn.getFluidLevel()
			.getChaseTarget() - drawn.getFillState()) < 0.001f, "Its level goes to what it holds");
	}

	private static BlockPos headOffset(PackedDesign design) {
		for (PackedDesign.Entry entry : design.entries())
			if (com.createengines.registry.CEBlocks.CYLINDER_HEAD.has(entry.state()))
				return entry.offset();
		throw new AssertionError("No head in the design");
	}
}
