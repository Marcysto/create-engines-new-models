package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.starter.StarterBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Starting a packed engine: it stands until a starter put against its casing turns it over, by the rules a full engine's
 * starters keep, and a running one stays running through a save.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackStartingGameTests {

	private static final BlockPos PACK = new BlockPos(12, 2, 2);

	private static PackedEngineBlockEntity packAt(GameTestHelper helper, BlockPos at, PackedDesign design) {
		helper.setBlock(at, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(at);
		pack.pack(design, PackSize.HALF);
		return pack;
	}

	private static StarterBlockEntity starterIn(GameTestHelper helper, BlockPos at) {
		return (StarterBlockEntity) helper.getLevel()
			.getBlockEntity(at);
	}

	private static boolean running(PackedEngineBlockEntity pack) {
		return pack.summary() != null && pack.summary()
			.state() == EngineState.RUNNING && pack.getSpeed() != 0;
	}

	@GameTest(template = "empty_large", batch = "pack-start", timeoutTicks = 900)
	public static void aPackStandsUntilAStarterOnItsCasingTurnsIt(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, PackedEngineGameTests.design(helper));
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(pack.getSpeed() == 0 && pack.summary() != null && !pack.summary()
				.state()
				.turning(), "A fuelled pack with no starter stands: " + pack.summary());
			BlockPos starter = PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
			helper.assertTrue(!starter.below()
				.equals(pack.getBlockPos()), "This starter is against another cell of the casing than the pack's own");
			helper.runAfterDelay(300, () -> {
				helper.assertTrue(running(pack), "The starter should have started the pack: " + pack.summary());
				helper.assertTrue(pack.calculateAddedStressCapacity() > 0, "A running pack offers capacity");
				helper.assertTrue(pack.getBlockPos()
					.equals(starterIn(helper, starter).primaryPos()), "The starter knows what it is on");
				PackRigs.clear(helper, starter);
				helper.runAfterDelay(100, () -> {
					helper.assertTrue(running(pack), "With the starter taken away it runs on: " + pack.summary());
					helper.succeed();
				});
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-start", timeoutTicks = 600)
	public static void aStarterLetsGoWhenItsPackIsBroken(GameTestHelper helper) {
		// Dry, so it stays cranked and the starter goes on drawing on its drive
		PackedEngineBlockEntity pack = packAt(helper, PACK, dry(helper));
		BlockPos starter = PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		helper.runAfterDelay(100, () -> {
			StarterBlockEntity entity = starterIn(helper, starter);
			helper.assertTrue(entity.isTurning() && entity.drag() > 0, "Cranking a dry pack loads the starter's drive: " + entity.drag());
			helper.destroyBlock(PACK);
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(!entity.isTurning() && entity.drag() == 0 && entity.primaryPos() == null,
					"A starter with its pack gone draws nothing: " + entity.drag());
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-start", timeoutTicks = 900)
	public static void aPackCannotCrankItselfFromItsOwnShaft(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, dry(helper));
		Direction face = helper.getBlockState(PACK)
			.getValue(DirectionalKineticBlock.FACING);
		helper.assertTrue(face.getAxis() == Direction.Axis.X, "The test's loop is built for a shaft along X: " + face);
		BlockPos own = pack.getBlockPos();
		BlockPos corner = pack.casing()
			.corner(own);
		int top = corner.getY() + pack.casing()
			.cells()
			.getY();
		helper.assertTrue(pack.casing()
			.cells()
			.getZ() == 2, "The loop and the outside starter each take one of two rows");
		int otherZ = own.getZ() == corner.getZ() ? corner.getZ() + 1 : corner.getZ();
		Direction loopSide = own.getZ() == corner.getZ() ? Direction.NORTH : Direction.SOUTH;

		// Out of the shaft face, up, over and down into a second starter on top of the pack's own column
		BlockPos out = own.relative(face);
		gearbox(helper, out);
		for (int y = own.getY() + 1; y <= top; y++)
			PackRigs.set(helper, new BlockPos(out.getX(), y, out.getZ()), AllBlocks.SHAFT.getDefaultState()
				.setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.Y));
		gearbox(helper, new BlockPos(out.getX(), top + 1, out.getZ()));
		gearbox(helper, new BlockPos(own.getX(), top + 1, own.getZ()));
		BlockPos looped = new BlockPos(own.getX(), top, own.getZ());
		PackRigs.starter(helper, looped, 0, loopSide);

		BlockPos outside = new BlockPos(own.getX(), top, otherZ);
		PackRigs.starter(helper, outside, TestEngine.MOTOR_RPM, loopSide.getOpposite());
		helper.runAfterDelay(100, () -> {
			StarterBlockEntity fed = starterIn(helper, looped);
			helper.assertTrue(fed.getSpeed() != 0, "The pack's shaft reaches the second starter");
			helper.assertTrue(fed.isUnfed() && !fed.isTurning(), "A starter fed by the pack's own shaft does not crank it");
			float cranked = Math.abs(pack.engine()
				.crank()
				.getTheoreticalSpeed());
			PackRigs.clear(helper, outside);
			helper.runAfterDelay(300, () -> {
				float now = Math.abs(pack.engine()
					.crank()
					.getTheoreticalSpeed());
				helper.assertTrue(fed.isUnfed() && !fed.isTurning() && now < cranked,
					"A dry pack left to its own shaft only runs down: " + now + " from " + cranked);
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-start", timeoutTicks = 900)
	public static void aSparkPackCranksFromItsOwnBatteries(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
		PackedEngineBlockEntity pack = packAt(helper, PACK, capture(helper));
		// Nothing on its input
		PackRigs.starter(helper, pack, 0);
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(running(pack), "The batteries in the design should have started the pack: " + pack.summary());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-start", timeoutTicks = 900)
	public static void aRunningPackStaysRunningThroughASaveButNotThroughItsItem(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, PackedEngineGameTests.design(helper));
		BlockPos starter = PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		BlockPos loadedAt = PACK.offset(0, 0, 5);
		BlockPos placedAt = PACK.offset(0, 0, 10);
		helper.runAfterDelay(300, () -> {
			PackRigs.clear(helper, starter);
			helper.runAfterDelay(20, () -> {
				helper.assertTrue(running(pack), "The pack should be running: " + pack.summary());
				CompoundTag saved = pack.saveWithFullMetadata(helper.getLevel()
					.registryAccess());
				var drops = Block.getDrops(helper.getBlockState(PACK), helper.getLevel(), helper.absolutePos(PACK), pack,
					helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(Items.NETHERITE_PICKAXE));
				PackedEngineBlockEntity loaded = empty(helper, loadedAt);
				loaded.loadWithComponents(saved, helper.getLevel()
					.registryAccess());
				PackedEngineBlockEntity placed = empty(helper, placedAt);
				placed.applyComponentsFromItemStack(drops.get(0));
				helper.runAfterDelay(100, () -> {
					helper.assertTrue(running(loaded), "A pack loaded from a save carries on running: " + loaded.summary());
					helper.assertTrue(placed.engine() != null && placed.getSpeed() == 0,
						"A pack put down from its item stands still: " + placed.summary());
					helper.succeed();
				});
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-start", timeoutTicks = 900)
	public static void aDrownedPackNeedsItsStarterAgain(GameTestHelper helper) {
		PackedEngineBlockEntity pack = packAt(helper, PACK, PackedEngineGameTests.design(helper));
		BlockPos starter = PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		helper.runAfterDelay(300, () -> {
			PackRigs.clear(helper, starter);
			helper.runAfterDelay(20, () -> {
				helper.assertTrue(running(pack), "The pack should be running: " + pack.summary());
				wet(helper, true);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(pack.getSpeed() == 0, "Under water it offers nothing");
					wet(helper, false);
					helper.runAfterDelay(100, () -> {
						helper.assertTrue(pack.getSpeed() == 0, "Drained, it stands until it is cranked: " + pack.summary());
						PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
						helper.runAfterDelay(300, () -> {
							helper.assertTrue(running(pack), "Its starter brings it back: " + pack.summary());
							helper.succeed();
						});
					});
				});
			});
		});
	}

	private static void wet(GameTestHelper helper, boolean wet) {
		helper.setBlock(PACK, helper.getBlockState(PACK)
			.setValue(ProperWaterloggedBlock.WATERLOGGED, wet));
	}

	private static PackedEngineBlockEntity empty(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		return (PackedEngineBlockEntity) helper.getBlockEntity(at);
	}

	private static void gearbox(GameTestHelper helper, BlockPos at) {
		PackRigs.set(helper, at, AllBlocks.GEARBOX.getDefaultState()
			.setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.Z));
	}

	private static PackedDesign dry(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		return capture(helper);
	}

	/** The test engine built at the structure's corner as a design: everything but the motor under it. */
	private static PackedDesign capture(GameTestHelper helper) {
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 1; y <= 6; y++)
				for (int z = 1; z <= 5; z++)
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir())
						blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
		return PackedDesign.capture(helper.getLevel(), blocks);
	}
}
