package com.createengines.gametest;

import static com.createengines.gametest.HeadPipesCompatGameTests.bend;
import static com.createengines.gametest.PackPipesCompatGameTests.pipe;
import static com.createengines.gametest.PackPipesCompatGameTests.pump;
import static com.createengines.gametest.PackPipesCompatGameTests.tank;
import static com.createengines.gametest.PackStoresGameTests.diesel;

import com.createengines.CreateEngines;
import com.createengines.content.jerrycan.JerryCanItem;
import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Sumps and radiators standing in the world, on pipes under Create: Pipes'n Physics ({@code PipesNPhysicsCompat}): they fill
 * as any tank would, a sump's every tank however full its others are, and nothing runs back out of them but a sump's used oil,
 * underneath. The tests named {@code underPipesPhysics...} with a tank in them only pass over without the mod; to run them, put
 * its jar (3.4.0 was run) in a GameTest run's mods folder.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SumpRadiatorPipesCompatGameTests {

	private static final String MOD = "pipesnphysics";

	private static FluidStack oil(int amount) {
		return new FluidStack(CEFluids.ENGINE_OIL.get()
			.getSource(), amount);
	}

	private static FluidStack coolant(int amount) {
		return new FluidStack(CEFluids.COOLANT.get()
			.getSource(), amount);
	}

	/** A pan with its oil and coolant tanks full and this much used oil. */
	private static SumpBlockEntity pan(GameTestHelper helper, BlockPos at, int used) {
		SumpBlockEntity sump = emptyPan(helper, at, used);
		sump.tank()
			.fill(oil(SumpBlockEntity.CAPACITY), FluidAction.EXECUTE);
		sump.coolantTank()
			.fill(coolant(SumpBlockEntity.COOLANT_CAPACITY), FluidAction.EXECUTE);
		return sump;
	}

	private static SumpBlockEntity emptyPan(GameTestHelper helper, BlockPos at, int used) {
		helper.setBlock(at, CEBlocks.SUMP.getDefaultState());
		SumpBlockEntity sump = (SumpBlockEntity) helper.getBlockEntity(at);
		if (used > 0)
			sump.usedTank()
				.fill(new FluidStack(CEFluids.USED_OIL.get()
					.getSource(), used), FluidAction.EXECUTE);
		return sump;
	}

	private static boolean holdsAll(SumpBlockEntity sump, int used) {
		return sump.tank()
			.getFluidAmount() == SumpBlockEntity.CAPACITY && sump.coolantTank()
				.getFluidAmount() == SumpBlockEntity.COOLANT_CAPACITY && sump.usedTank()
					.getFluidAmount() == used;
	}

	private static String held(SumpBlockEntity sump) {
		return "oil " + sump.tank()
			.getFluidAmount() + ", used " + sump.usedTank()
				.getFluidAmount() + ", coolant " + sump.coolantTank()
					.getFluidAmount() + ", pilot " + sump.pilotTank()
						.getFluidAmount();
	}

	private static RadiatorBlockEntity radiator(GameTestHelper helper, BlockPos at, int amount) {
		helper.setBlock(at, CEBlocks.RADIATOR.getDefaultState());
		RadiatorBlockEntity radiator = (RadiatorBlockEntity) helper.getBlockEntity(at);
		if (amount > 0)
			radiator.tank()
				.fill(coolant(amount), FluidAction.EXECUTE);
		return radiator;
	}

	private static int inTank(FluidTankBlockEntity tank) {
		return tank.getTankInventory()
			.getFluidAmount();
	}

	private static IFluidHandler face(GameTestHelper helper, BlockPos at, Direction side) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), side);
	}

	/** Under the mod a radiator gives a pipe nothing and a sump its used oil below only; asking with no side is unchanged. */
	@GameTest(template = "empty", timeoutTicks = 100)
	public static void underPipesPhysicsOnlySomeFacesOfASumpAndRadiatorGiveBack(GameTestHelper helper) {
		boolean under = ModList.get()
			.isLoaded(MOD);
		BlockPos pan = new BlockPos(2, 2, 3);
		BlockPos radiator = new BlockPos(5, 2, 3);
		emptyPan(helper, pan, 300);
		radiator(helper, radiator, 500);
		for (Direction side : Direction.values()) {
			IFluidHandler sumpFace = face(helper, pan, side);
			helper.assertTrue(sumpFace.fill(oil(100), FluidAction.EXECUTE) == 100, "A pan takes oil on " + side);
			boolean drawn = !sumpFace.drain(1, FluidAction.SIMULATE)
				.isEmpty();
			helper.assertTrue(drawn == (!under || side == Direction.DOWN), "Used oil out of a pan's " + side + ": " + drawn);
			IFluidHandler loop = face(helper, radiator, side);
			helper.assertTrue(loop.fill(coolant(10), FluidAction.EXECUTE) == 10, "A radiator takes coolant on " + side);
			drawn = !loop.drain(1, FluidAction.SIMULATE)
				.isEmpty();
			helper.assertTrue(drawn != under, "Coolant out of a radiator's " + side + ": " + drawn);
		}
		for (BlockPos at : new BlockPos[] { pan, radiator })
			helper.assertTrue(!face(helper, at, null).drain(1, FluidAction.SIMULATE)
				.isEmpty(), "With no side it gives at " + at);
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aHandStillDrawsFromASumpAndARadiator(GameTestHelper helper) {
		BlockPos pan = new BlockPos(2, 2, 3);
		BlockPos radiator = new BlockPos(5, 2, 3);
		SumpBlockEntity sump = emptyPan(helper, pan, 500);
		RadiatorBlockEntity loop = radiator(helper, radiator, 1000);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
		helper.useBlock(radiator, player);
		helper.assertTrue(player.getMainHandItem()
			.is(CEFluids.COOLANT.get()
				.getBucket()) && loop.tank()
					.isEmpty(), "A bucket draws the coolant");
		player.setItemInHand(InteractionHand.MAIN_HAND, CEItems.JERRY_CAN.asStack());
		helper.useBlock(pan, player);
		helper.assertTrue(sump.usedTank()
			.isEmpty() && JerryCanItem.handler(player.getMainHandItem())
				.getFluidInTank(0)
				.getAmount() == 500, "A Jerry Can draws the used oil");
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsNothingRunsOutOfARadiator(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos beside = new BlockPos(8, 4, 4);
		BlockPos pumped = new BlockPos(8, 4, 10);
		RadiatorBlockEntity first = radiator(helper, beside, 1000);
		FluidTankBlockEntity level = tank(helper, beside.west(2), 0);
		pipe(helper, beside.west(), Direction.Axis.X);
		FluidTankBlockEntity below = tank(helper, beside.east()
			.below(), 0);
		bend(helper, beside.east(), Direction.WEST, Direction.DOWN);
		RadiatorBlockEntity second = radiator(helper, pumped, 1000);
		FluidTankBlockEntity drawn = tank(helper, pumped.east(4), 0);
		pump(helper, pumped.east(2), Direction.EAST);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(first.tank()
				.getFluidAmount() == 1000 && inTank(level) == 0 && inTank(below) == 0,
				"Nothing ran into the tanks: " + first.tank()
					.getFluidAmount() + " left");
			helper.assertTrue(second.tank()
				.getFluidAmount() == 1000 && inTank(drawn) == 0, "The pump got nothing out: " + inTank(drawn));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsTanksFillARadiator(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos level = new BlockPos(8, 4, 4);
		BlockPos under = new BlockPos(8, 4, 10);
		BlockPos pumped = new BlockPos(8, 4, 16);
		RadiatorBlockEntity first = radiator(helper, level, 0);
		tank(helper, level.east(2), 0).getTankInventory()
			.fill(coolant(8000), FluidAction.EXECUTE);
		pipe(helper, level.east(), Direction.Axis.X);
		RadiatorBlockEntity second = radiator(helper, under, 0);
		tank(helper, under.above()
			.east(), 0)
				.getTankInventory()
				.fill(coolant(8000), FluidAction.EXECUTE);
		bend(helper, under.above(), Direction.DOWN, Direction.EAST);
		RadiatorBlockEntity third = radiator(helper, pumped, 0);
		tank(helper, pumped.east(4), 0).getTankInventory()
			.fill(coolant(8000), FluidAction.EXECUTE);
		pump(helper, pumped.east(2), Direction.WEST);
		helper.runAfterDelay(100, () -> {
			for (RadiatorBlockEntity radiator : new RadiatorBlockEntity[] { first, second, third })
				helper.assertTrue(radiator.tank()
					.getFluidAmount() == 1000, "Filled at " + radiator.getBlockPos() + ": " + radiator.tank()
						.getFluidAmount());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsTanksFillEveryTankOfASump(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		// Each pan holds used oil, which must not run into a line and stop it
		BlockPos oiled = new BlockPos(8, 4, 8);
		SumpBlockEntity empty = emptyPan(helper, oiled, SumpBlockEntity.USED_CAPACITY);
		tank(helper, oiled.east(2), 0).getTankInventory()
			.fill(oil(8000), FluidAction.EXECUTE);
		pipe(helper, oiled.east(), Direction.Axis.X);
		tank(helper, oiled.west(2), 0).getTankInventory()
			.fill(coolant(8000), FluidAction.EXECUTE);
		pipe(helper, oiled.west(), Direction.Axis.X);
		// Pilot fuel last, into a pan whose other tanks are full, from a tank that stands lower than they do
		BlockPos full = new BlockPos(8, 4, 16);
		SumpBlockEntity filled = pan(helper, full, SumpBlockEntity.USED_CAPACITY);
		tank(helper, full.east(2), 0).getTankInventory()
			.fill(diesel(5000), FluidAction.EXECUTE);
		pipe(helper, full.east(), Direction.Axis.X);
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(holdsAll(empty, SumpBlockEntity.USED_CAPACITY), "Both lines filled the pan: " + held(empty));
			helper.assertTrue(holdsAll(filled, SumpBlockEntity.USED_CAPACITY) && filled.pilotTank()
				.getFluidAmount() == SumpBlockEntity.PILOT_CAPACITY, "The pilot line filled a full pan: " + held(filled));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsNothingRunsOutOfASumpsSides(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos beside = new BlockPos(8, 4, 4);
		BlockPos pumped = new BlockPos(8, 4, 12);
		SumpBlockEntity first = pan(helper, beside, 300);
		FluidTankBlockEntity east = tank(helper, beside.east(2), 0);
		pipe(helper, beside.east(), Direction.Axis.X);
		FluidTankBlockEntity west = tank(helper, beside.west(2), 0);
		pipe(helper, beside.west(), Direction.Axis.X);
		SumpBlockEntity second = pan(helper, pumped, 300);
		FluidTankBlockEntity drawn = tank(helper, pumped.east(4), 0);
		pump(helper, pumped.east(2), Direction.EAST);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(holdsAll(first, 300) && inTank(east) == 0 && inTank(west) == 0,
				"Nothing ran into the tanks: " + held(first));
			helper.assertTrue(holdsAll(second, 300) && inTank(drawn) == 0, "The pump got nothing out: " + held(second));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = "pack-pipes", timeoutTicks = 300)
	public static void underPipesPhysicsUsedOilDrainsFromBelowASump(GameTestHelper helper) {
		if (CompatChecks.absent(helper, MOD))
			return;
		BlockPos at = new BlockPos(8, 4, 8);
		SumpBlockEntity sump = pan(helper, at, 300);
		FluidTankBlockEntity below = tank(helper, at.below(2), 0);
		pipe(helper, at.below(), Direction.Axis.Y);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(CEFluids.isUsedOil(below.getTankInventory()
				.getFluid()) && inTank(below) == 300, "The used oil ran out underneath: " + inTank(below));
			helper.assertTrue(holdsAll(sump, 0), "The oil and coolant stayed: " + held(sump));
			helper.succeed();
		});
	}
}
