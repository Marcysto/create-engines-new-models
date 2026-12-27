package com.createengines.gametest;

import static com.createengines.gametest.PackStoresGameTests.STORE;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackUnpacker;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Other mods' blocks in a pack (benchtop designer, docs/ROADMAP-3.0.md, stage 4; {@code bits_n_bobs.pack-*} and
 * {@code create_connected.pack-*} in src/smoke/compat-checks.txt): packed, run, unpacked, nothing lost. Their blocks are
 * reached by their registry ids, so this compiles without either mod.
 * <p>
 * Without the mod loaded these only pass over; with {@code create_engines.requireBitsNBobs} or
 * {@code create_engines.requireConnected} set, as that mod's row does, a missing mod is a failure.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackCompatGameTests {

	private static final String BITS = "bits_n_bobs";
	private static final String CONNECTED = "create_connected";

	private static boolean absent(GameTestHelper helper, String mod, String require) {
		boolean absent = CompatChecks.absent(helper, mod);
		helper.assertTrue(!absent || !Boolean.getBoolean(require), "The run requires " + mod + " but it is not loaded");
		return absent;
	}

	private static Block block(GameTestHelper helper, String id) {
		Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
		helper.assertTrue(block != Blocks.AIR, "No block " + id);
		return block;
	}

	/** Where the design's block of this kind with the lowest height stands once the pack at {@code PACK} is unpacked. */
	private static BlockPos unpacked(PackedDesign design, Predicate<BlockState> kind) {
		BlockPos lowest = null;
		for (PackedDesign.Entry entry : design.entries())
			if (kind.test(entry.state()) && (lowest == null || entry.offset()
				.getY() < lowest.getY()))
				lowest = entry.offset();
		if (lowest == null)
			throw new AssertionError("The design has no such block");
		return PackUnpackGameTests.PACK.offset(lowest);
	}

	/** A small flanged cogwheel, with or without a chain on it: the 1.20.1 build makes the chained one a block of its own. */
	private static boolean flanged(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock())
			.getPath()
			.startsWith("small_flanged_cogwheel");
	}

	private static PackUnpacker.Result unpack(GameTestHelper helper, PackedEngineBlockEntity pack) {
		return PackUnpacker.unpack(helper.makeMockPlayer(GameType.SURVIVAL), helper.getLevel(), pack.getBlockPos());
	}

	private static IFluidHandler fluids(GameTestHelper helper, BlockPos at) {
		return helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(at), null);
	}

	private static IItemHandler items(GameTestHelper helper, BlockPos at) {
		return helper.getLevel()
			.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(at), null);
	}

	@GameTest(template = "empty_large", batch = "pack-compat", timeoutTicks = 400)
	public static void compatCheckConnectedVesselFeedsAPack(GameTestHelper helper) {
		if (absent(helper, CONNECTED, "create_engines.requireConnected"))
			return;
		Block vessel = block(helper, CONNECTED + ":fluid_vessel");
		PackStoresGameTests.dryEngineWithPipe(helper);
		BlockState along = vessel.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X);
		helper.setBlock(STORE, along);
		helper.setBlock(STORE.east(), along);
		helper.runAfterDelay(10, () -> {
			IFluidHandler tank = fluids(helper, STORE);
			helper.assertTrue(tank != null && tank.fill(PackStoresGameTests.diesel(12000), FluidAction.EXECUTE) == 12000,
				"Two cells of vessel take 12 buckets");
			PackedDesign design = PackStoresGameTests.capture(helper);
			PackedEngine running = PackStoresGameTests.start(helper, design);
			String problem = PackStoresGameTests.role(running, design, state -> state.is(vessel)) != PackRules.Role.FLUID
				? "a vessel on a fuel pipe is not taken as the pack's tank" : null;
			PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, design, PackSize.HALF);
			String refused = problem;
			helper.runAfterDelay(100, () -> {
				String found = refused;
				String kept = null;
				if (pack.engine() == null || pack.engine()
					.summary() == null || pack.engine()
						.summary()
						.state() != EngineState.RUNNING)
					found = "a pack fuelled from a vessel does not run";
				// The starter stands where the engine is to be set down
				PackRigs.clear(helper, PackRigs.starterAt(pack));
				PackedDesign ran = pack.currentDesign();
				PackUnpacker.Result result = unpack(helper, pack);
				helper.assertTrue(result.status() == PackUnpacker.Status.UNPACKED, "It unpacks: " + result);
				BlockPos first = unpacked(ran, state -> state.is(vessel));
				IFluidHandler after = fluids(helper, first);
				int left = after == null ? 0 : after.getFluidInTank(0)
					.getAmount();
				int head = ((CylinderHeadBlockEntity) helper.getLevel()
					.getBlockEntity(helper.absolutePos(unpacked(ran, CEBlocks.CYLINDER_HEAD::has)))).tank()
						.getFluidAmount();
				if (!(left > 0 && head > 0 && left + head <= 12000 && left + head > 11000))
					kept = "fuel was lost or made: " + left + " in the vessel, " + head + " in the head";
				else if (!oneStore(helper, first, ran, vessel))
					kept = "the two cells came back as two vessels";
				var results = new java.util.LinkedHashMap<String, String>();
				results.put("create_connected.pack-vessel", found);
				results.put("create_connected.pack-vessel-kept", kept);
				CompatChecks.settleAll(helper, results);
			});
		});
	}

	/** Whether every cell of {@code kind} the design holds names the same controller where it now stands. */
	private static boolean oneStore(GameTestHelper helper, BlockPos first, PackedDesign design, Block kind) {
		List<BlockPos> controllers = new ArrayList<>();
		for (PackedDesign.Entry entry : design.entries())
			if (entry.state()
				.is(kind) && helper.getLevel()
					.getBlockEntity(helper.absolutePos(PackUnpackGameTests.PACK.offset(entry.offset()))) instanceof IMultiBlockEntityContainer cell)
				controllers.add(cell.getController());
		return controllers.size() == 2 && controllers.get(0)
			.equals(controllers.get(1));
	}

	@GameTest(template = "empty_large", batch = "pack-compat", timeoutTicks = 400)
	public static void compatCheckConnectedSiloIsCarried(GameTestHelper helper) {
		if (absent(helper, CONNECTED, "create_engines.requireConnected"))
			return;
		Block silo = block(helper, CONNECTED + ":item_silo");
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		// Beside the cogwheel the crank line ends in, two cells tall
		BlockPos foot = new BlockPos(6, 2, 2);
		helper.setBlock(foot, silo.defaultBlockState());
		helper.setBlock(foot.above(), silo.defaultBlockState());
		helper.runAfterDelay(10, () -> {
			IItemHandler items = items(helper, foot);
			helper.assertTrue(items != null, "The silo takes items");
			ItemStack left = new ItemStack(Items.DIAMOND, 64);
			for (int slot = 0; slot < items.getSlots() && !left.isEmpty(); slot++)
				left = items.insertItem(slot, left, false);
			helper.assertTrue(left.isEmpty(), "The diamonds are in the silo");
			PackedDesign design = PackStoresGameTests.capture(helper);
			PackedEngine running = PackStoresGameTests.start(helper, design);
			String problem = PackStoresGameTests.role(running, design, state -> state.is(silo)) != PackRules.Role.CARRIED
				? "a silo against the engine is not carried" : null;
			PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, design, PackSize.QUARTER);
			helper.runAfterDelay(40, () -> {
				String found = problem;
				PackedDesign ran = pack.currentDesign();
				PackUnpacker.Result result = unpack(helper, pack);
				helper.assertTrue(result.status() == PackUnpacker.Status.UNPACKED, "It unpacks: " + result);
				BlockPos at = unpacked(ran, state -> state.is(silo));
				IItemHandler after = items(helper, at);
				int count = 0;
				for (int slot = 0; after != null && slot < after.getSlots(); slot++)
					if (after.getStackInSlot(slot)
						.is(Items.DIAMOND))
						count += after.getStackInSlot(slot)
							.getCount();
				if (found == null && count != 64)
					found = "the silo came back with " + count + " of its 64 diamonds";
				if (found == null && !oneStore(helper, at, ran, silo))
					found = "the two cells came back as two silos";
				CompatChecks.settle(helper, "create_connected.pack-silo", found);
			});
		});
	}

	@GameTest(template = "empty_large", batch = "pack-compat", timeoutTicks = 400)
	public static void compatCheckBitsChainTurnsInAPack(GameTestHelper helper) {
		if (absent(helper, BITS, "create_engines.requireBitsNBobs"))
			return;
		Block cog = block(helper, BITS + ":small_flanged_cogwheel");
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		// A chain from the end of the drive line to a second cogwheel three blocks to the side, with a shaft off that one
		BlockPos near = new BlockPos(6, 2, 2);
		BlockPos far = new BlockPos(6, 2, 5);
		BlockPos shaft = far.east();
		BlockState turned = cog.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		helper.setBlock(near, turned);
		helper.setBlock(far, turned);
		helper.setBlock(shaft, TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
		helper.runAfterDelay(5, () -> {
			BitsChain.place(helper, near, far);
			helper.runAfterDelay(5, () -> {
				PackedDesign design = PackStoresGameTests.capture(helper);
				PackedEngine running = PackStoresGameTests.start(helper, design);
				String packs = PackStoresGameTests.role(running, design, PackCompatGameTests::flanged) != PackRules.Role.DRIVE
					? "a flanged cogwheel on the drive line is not taken for part of it" : null;
				String found = null;
				for (int i = 0; i < 40; i++)
					running.tick();
				BlockPos inside = PackedEngine.CORNER.offset(offset(design, AllBlocks.SHAFT::has, 2));
				KineticBlockEntity turning = (KineticBlockEntity) running.level()
					.getBlockEntity(inside);
				if (turning.getSpeed() == 0)
					found = "the chain does not turn its far cogwheel in a pack";
				else if (!inside.equals(running.ports()
					.output()))
					found = "the shaft at the end of the chain is not the pack's output: " + running.ports();
				PackedEngineBlockEntity pack = PackUnpackGameTests.standingPack(helper, design, PackSize.HALF);
				String turns = found;
				helper.runAfterDelay(40, () -> {
					PackedDesign ran = pack.currentDesign();
					PackUnpacker.Result result = unpack(helper, pack);
					helper.assertTrue(result.status() == PackUnpacker.Status.UNPACKED, "It unpacks: " + result);
					var results = new java.util.LinkedHashMap<String, String>();
					results.put("bits_n_bobs.pack-chain", packs);
					results.put("bits_n_bobs.pack-turns", turns);
					results.put("bits_n_bobs.pack-unpack", BitsChain.kept(helper, unpacked(ran, PackCompatGameTests::flanged)) ? null
						: "the chain is not there after unpacking");
					CompatChecks.settleAll(helper, results);
				});
			});
		});
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckBitsNBobsEngineRuns(GameTestHelper helper) {
		if (!absent(helper, BITS, "create_engines.requireBitsNBobs"))
			CompatRigs.runsOn(helper, "bits_n_bobs.runs", "create_engines:diesel", false);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckConnectedEngineRuns(GameTestHelper helper) {
		if (!absent(helper, CONNECTED, "create_engines.requireConnected"))
			CompatRigs.runsOn(helper, "create_connected.runs", "create_engines:diesel", false);
	}

	@GameTest(template = "empty")
	public static void compatCheckBitsNBobsContraptionsAreRefused(GameTestHelper helper) {
		if (!absent(helper, BITS, "create_engines.requireBitsNBobs"))
			refused(helper, "bits_n_bobs.pack-refused", BITS + ":chain_pulley", BITS + ":cogwheel_chain_carriage",
				BITS + ":flywheel_bearing");
	}

	@GameTest(template = "empty")
	public static void compatCheckConnectedCranksAreRefused(GameTestHelper helper) {
		if (!absent(helper, CONNECTED, "create_engines.requireConnected"))
			refused(helper, "create_connected.pack-refused", CONNECTED + ":crank_wheel", CONNECTED + ":large_crank_wheel");
	}

	/**
	 * The designer refuses the test engine with any of {@code ids} against it. The first must be there; an older build of a mod
	 * may lack the others (Bits 'n' Bobs has no chain carriage on 1.20.1).
	 */
	private static void refused(GameTestHelper helper, String check, String... ids) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		BlockPos beside = new BlockPos(6, 2, 2);
		String wrong = null;
		for (String id : ids) {
			if (!id.equals(ids[0]) && !BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(id)))
				continue;
			BlockState state = block(helper, id).defaultBlockState();
			// Without neighbour updates, so that nothing that wants a support falls off
			helper.getLevel()
				.setBlock(helper.absolutePos(beside), state, 2 | 16);
			List<BlockPos> blocks = new ArrayList<>();
			for (int x = 0; x <= 7; x++)
				for (int y = 1; y <= 6; y++)
					for (int z = 1; z <= 5; z++)
						if (!helper.getBlockState(new BlockPos(x, y, z))
							.isAir())
							blocks.add(helper.absolutePos(new BlockPos(x, y, z)));
			if (PackRules.check(helper.getLevel(), blocks)
				.reason() != PackRules.Reason.REFUSED_BLOCKS)
				wrong = id + " is not refused";
		}
		CompatChecks.settle(helper, check, wrong);
	}

	/** The offset of the design's block of a kind that lies furthest along z. */
	private static BlockPos offset(PackedDesign design, java.util.function.Predicate<BlockState> kind, int atLeastZ) {
		BlockPos found = null;
		for (PackedDesign.Entry entry : design.entries())
			if (kind.test(entry.state()) && entry.offset()
				.getZ() >= atLeastZ && (found == null || entry.offset()
					.getZ() > found.getZ()))
				found = entry.offset();
		if (found == null)
			throw new AssertionError("No such block in the design");
		return found;
	}
}
