package com.createengines.client;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.pack.BenchtopDesignerBlock;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.assembly.PackPlan;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The trailer's packed engines (benchtop designer): a full-size four at the back of the pad, that engine packed at half, a quarter
 * and an eighth in a row in front of it, each turning a shaft, the Benchtop Designer beside them, and a Deployer line building
 * the half-size pack from its plan, over and over.
 */
final class ShowcaseRunPacks {

	static final int PACK_BAY = 30;
	/** Where the row of packs stands, in front of the full engine. */
	private static final int ROW_Z = 11;
	private static final BlockPos DESIGNER = new BlockPos(17, 0, ROW_Z);
	private static final BlockPos DEPOT = new BlockPos(20, 0, ROW_Z);
	private static final BlockPos DEPLOYER = DEPOT.above(2);

	private static final List<BlockPos> PACKS = new ArrayList<>();
	/** The plan the line builds from, once the engine has been packed. */
	private static ItemStack plan = ItemStack.EMPTY;

	private ShowcaseRunPacks() {
	}

	/**
	 * The trailer's pad as a scene, so its engine is timed and started with the rest, and the steps that pack that engine once
	 * it is fuelled and tend the packs for the rest of the run.
	 */
	static void schedule() {
		ShowcaseRun.SCENES.add(new ShowcaseRun.Scene("packs", PACK_BAY, new BlockPos(1, ShowcaseRun.CY, ShowcaseRun.CZ), true,
			List.of(new ShowcaseRun.View("hero", 6, 4, ShowcaseRun.CZ, -40, 14, 10))));
		ShowcaseRun.STEPS.add(new ShowcaseRun.Step(200,
			() -> ShowcaseRun.server(server -> pack(server.overworld()))));
		for (int tick = 220; tick < 9000; tick += 10)
			ShowcaseRun.STEPS.add(new ShowcaseRun.Step(tick,
				() -> ShowcaseRun.server(server -> tend(server.overworld()))));
	}

	/** Packs the full-size engine of the pad as it stands, at every size, and sets the line up. */
	static void pack(ServerLevel level) {
		BlockPos at = ShowcaseRun.pad(PACK_BAY);
		PackedDesign design = capture(level, at);
		if (design == null) {
			CreateEngines.LOGGER.error("Showcase: the engine to pack was refused");
			return;
		}
		PACKS.clear();
		int x = 0;
		for (PackSize size : PackSize.values()) {
			x = place(level, at.offset(x, 0, ROW_Z), design, size) + 2;
		}
		level.setBlock(at.offset(DESIGNER), CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState()
			.setValue(BenchtopDesignerBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		line(level, at, design);
	}

	/** The pad's engine as a design: every block of it but the ones that stand it up and start it. */
	private static PackedDesign capture(ServerLevel level, BlockPos at) {
		List<BlockPos> blocks = new ArrayList<>();
		for (int x = 0; x <= 12; x++)
			for (int y = 1; y <= 7; y++)
				for (int z = ShowcaseRun.CZ - 3; z <= ShowcaseRun.CZ + 3; z++) {
					BlockState state = level.getBlockState(at.offset(x, y, z));
					if (!state.isAir() && !AllBlocks.CREATIVE_MOTOR.has(state) && !state.is(Blocks.REDSTONE_BLOCK))
						blocks.add(at.offset(x, y, z));
				}
		// What the designer would mark is left off, until it would pack the rest
		for (int pass = 0; pass < 4; pass++) {
			PackRules.Result verdict = PackRules.check(level, blocks);
			if (verdict.accepted())
				return PackedDesign.capture(level, blocks);
			if (verdict.offenders()
				.isEmpty())
				break;
			CreateEngines.LOGGER.info("Showcase: the designer refuses ({}), leaving {} blocks off", verdict.reason(),
				verdict.offenders()
					.size());
			blocks.removeAll(verdict.offenders());
		}
		return null;
	}

	/** A pack with its casing's lowest corner at {@code corner} and a shaft on its output; returns the casing's far x from the pad. */
	private static int place(ServerLevel level, BlockPos corner, PackedDesign design, PackSize size) {
		var casing = PackedEngine.casing(level, design, size);
		BlockPos pos = corner.offset(casing.shaft());
		level.setBlock(pos, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(PackedEngineBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack) {
			pack.pack(design, size);
			VisualSmokeTestPackStarter.against(level, pos);
			PACKS.add(pos);
		}
		Direction out = casing.face() == null ? Direction.EAST : casing.face();
		level.setBlock(pos.relative(out), AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, out.getAxis()), Block.UPDATE_ALL);
		level.setBlock(pos.relative(out, 2), AllBlocks.COGWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, out.getAxis()), Block.UPDATE_ALL);
		return corner.getX() - ShowcaseRun.pad(PACK_BAY)
			.getX() + casing.cells()
				.getX();
	}

	/** A depot under a powered Deployer, which builds the half-size pack from a plan of the design. */
	private static void line(ServerLevel level, BlockPos at, PackedDesign design) {
		PartPayment bill = new PartPayment();
		for (PackedDesign.Entry entry : design.entries()) {
			ItemStack part = new ItemStack(entry.state()
				.getBlock());
			if (!part.isEmpty())
				bill.add(part);
		}
		plan = PackPlan.plan(PackPlan.write(PackedEngineBlockEntity.packedTag(design, PackSize.HALF,
			PackedEngine.casing(level, design, PackSize.HALF)), bill));
		level.setBlock(at.offset(DEPOT), AllBlocks.DEPOT.getDefaultState(), Block.UPDATE_ALL);
		level.setBlock(at.offset(DEPLOYER), AllBlocks.DEPLOYER.getDefaultState()
			.setValue(DeployerBlock.FACING, Direction.DOWN)
			.setValue(DeployerBlock.AXIS_ALONG_FIRST_COORDINATE, false), Block.UPDATE_ALL);
		ShowcaseRunBuild.motor(level, at.offset(DEPLOYER)
			.north(), Direction.SOUTH, 32);
	}

	/** Keeps the packs fuelled and the line fed: a casing and the plan to start, then the part the engine asks for next. */
	static void tend(ServerLevel level) {
		for (BlockPos pos : PACKS)
			if (level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack && pack.engine() != null)
				pack.fluidCapability(null)
					.fill(new FluidStack(CEFluids.GASOLINE.get()
						.getSource(), 250), IFluidHandler.FluidAction.EXECUTE);
		if (plan.isEmpty())
			return;
		BlockPos at = ShowcaseRun.pad(PACK_BAY);
		IItemHandler hand = level.getCapability(Capabilities.ItemHandler.BLOCK, at.offset(DEPLOYER), null);
		if (hand == null || !(level.getBlockEntity(at.offset(DEPOT)) instanceof SmartBlockEntity entity))
			return;
		DepotBehaviour depot = entity.getBehaviour(DepotBehaviour.TYPE);
		ItemStack on = depot.getHeldItemStack();
		ItemStack wanted = on.is(CEPackItems.ENGINE_ASSEMBLY.get()) && PackPlan.read(on) != null
			? new ItemStack(PackPlan.next(PackPlan.read(on))) : plan.copy();
		if (!on.is(CEPackItems.ENGINE_ASSEMBLY.get()) && !on.is(CEPackItems.HALF_PACK_CASING.get()))
			depot.setHeldItem(new TransportedItemStack(new ItemStack(CEPackItems.HALF_PACK_CASING.get())));
		if (holds(hand, wanted))
			return;
		for (int slot = 0; slot < hand.getSlots(); slot++)
			hand.extractItem(slot, 64, false);
		hand.insertItem(0, wanted, false);
	}

	private static boolean holds(IItemHandler hand, ItemStack wanted) {
		for (int slot = 0; slot < hand.getSlots(); slot++)
			if (hand.getStackInSlot(slot)
				.is(wanted.getItem()))
				return true;
		return false;
	}
}
