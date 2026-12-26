package com.createengines.client;

import static com.createengines.client.VisualSmokeTest.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.compat.bits.BitsChains;
import com.createengines.content.EngineNoteSound;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlock;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Packed engines with other mods' blocks in them, beside the engine they were packed from, and what they are heard to do
 * (gradle {@code runVisualSmokeTestPacks}, which loads Create: Bits 'n' Bobs and Create: Connected; about two minutes). The
 * engine has a flanged cogwheel chain on its drive line, and a Fluid Vessel and an Item Silo joined to it. Every sound of this
 * mod started within each stage is logged ("PACK SOUND"). Part of {@link VisualSmokeTest}, and like it kept out of the jar.
 */
final class VisualSmokeTestPacks {

	private static final BlockPos COG = new BlockPos(6, 2, 2);
	private static final BlockPos FAR_COG = new BlockPos(6, 2, 5);
	private static final BlockPos PIPE = TestEngine.HEAD.east();
	private static final List<BlockPos> PACKS = new ArrayList<>();

	private VisualSmokeTestPacks() {
	}

	static void run(int start) {
		STEPS.add(new Step(start, () -> server(server -> addOns(server.overworld()))));
		STEPS.add(new Step(start + 20, () -> server(server -> chain(server.overworld()))));
		STEPS.add(new Step(start + 40, () -> view(9.5, 4.6, -2.5, 45, 25)));
		STEPS.add(new Step(start + 60, () -> shot("packs_full")));
		STEPS.add(new Step(start + 70, () -> server(server -> pack(server.overworld()))));
		// Each from the front and from behind, near enough to read the small ones
		for (int i = 0; i < PackSize.values().length; i++) {
			int size = i;
			String name = PackSize.values()[i].name()
				.toLowerCase(java.util.Locale.ROOT);
			double near = 2.6 - 0.7 * i;
			STEPS.add(new Step(start + 100 + i * 60, () -> lookAt(size, -near, 0)));
			STEPS.add(new Step(start + 125 + i * 60, () -> shot("packs_" + name)));
			STEPS.add(new Step(start + 130 + i * 60, () -> lookAt(size, near + 1.5, 180)));
			STEPS.add(new Step(start + 155 + i * 60, () -> shot("packs_" + name + "_back")));
		}
		report(start + 290, "running");
		STEPS.add(new Step(start + 300, () -> server(server -> {
			BlockPos pack = PACKS.get(0);
			server.overworld()
				.setBlock(pack, server.overworld()
					.getBlockState(pack)
					.setValue(BlockStateProperties.WATERLOGGED, true), 3);
		})));
		report(start + 400, "drowned");
		boosted(start + 401);
		designer(start + 805);
		links(start + 955);
		STEPS.add(new Step(start + 1050, () -> Minecraft.getInstance()
			.stop()));
	}

	/** The engine with a supercharger, then with a turbo instead, each packed alone within hearing, run and drowned. */
	private static void boosted(int start) {
		STEPS.add(new Step(start, () -> server(server -> {
			ServerLevel level = server.overworld();
			for (BlockPos at : PACKS)
				level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
			PACKS.clear();
			// Beside the head and turned at the crank's speed, by a second cogwheel on the drive line and a gearbox
			set(level, new BlockPos(5, 2, 1), TestEngine.axisX(AllBlocks.COGWHEEL.getDefaultState()));
			set(level, new BlockPos(4, 2, 1), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
			set(level, new BlockPos(3, 2, 1), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
			set(level, new BlockPos(2, 2, 1), AllBlocks.GEARBOX.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
			set(level, new BlockPos(2, 3, 1), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
			set(level, TestEngine.AIR_INTAKE, CEBlocks.SUPERCHARGER.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
			set(level, TestEngine.AIR_INTAKE.west(), CEBlocks.AIR_INTAKE.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.WEST));
			setDown(level, PackedDesign.capture(level, blocks(level)), PackSize.HALF);
			for (BlockPos part : List.of(new BlockPos(5, 2, 1), new BlockPos(4, 2, 1), new BlockPos(3, 2, 1), new BlockPos(2, 2, 1),
				new BlockPos(2, 3, 1), TestEngine.AIR_INTAKE.west()))
				set(level, part, Blocks.AIR.defaultBlockState());
			VisualSmokeTest.addTurbo(level, origin);
			setDown(level, PackedDesign.capture(level, blocks(level)), PackSize.HALF);
		})));
		STEPS.add(new Step(start + 5, () -> view(18, 1.4, -1.5, 0, 25)));
		report(start + 60, "boosted, starting");
		STEPS.add(new Step(start + 200, () -> shot("packs_boosted")));
		report(start + 201, "boosted");
		STEPS.add(new Step(start + 202, () -> server(server -> {
			for (BlockPos at : PACKS)
				set(server.overworld(), at.subtract(origin), server.overworld()
					.getBlockState(at)
					.setValue(BlockStateProperties.WATERLOGGED, true));
		})));
		report(start + 230, "boosted, just drowned");
		report(start + 400, "boosted, long drowned");
	}

	private static void set(ServerLevel level, BlockPos at, BlockState state) {
		level.setBlock(origin.offset(at), state, 3);
	}

	private static void setDown(ServerLevel level, PackedDesign design, PackSize size) {
		var casing = PackedEngine.casing(level, design, size);
		BlockPos at = origin.offset(12 + PACKS.size() * 8, 1, 2)
			.offset(casing.shaft());
		level.setBlock(at, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(PackedEngineBlock.FACING, Direction.EAST), 3);
		if (level.getBlockEntity(at) instanceof PackedEngineBlockEntity pack)
			pack.pack(design, size);
		VisualSmokeTestPackStarter.against(level, at);
		PACKS.add(at);
	}

	/** Two shafts and two cogwheels alone on the designer, joined by clicks as a player would. */
	private static void links(int start) {
		STEPS.add(new Step(start, () -> VisualSmokeTestDesigner.withDesigner(designer -> {
			ServerLevel level = (ServerLevel) designer.getLevel();
			for (BlockPos at : BlockPos.betweenClosed(origin.offset(0, 1, 1), origin.offset(7, 6, 5)))
				level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
			BlockState shaft = TestEngine.axisX(AllBlocks.SHAFT.getDefaultState());
			BlockState cog = modded("bits_n_bobs:small_flanged_cogwheel").setValue(BlockStateProperties.AXIS, Direction.Axis.X);
			set(level, new BlockPos(2, 1, 1), shaft);
			set(level, new BlockPos(2, 1, 5), shaft);
			set(level, new BlockPos(5, 1, 1), cog);
			set(level, new BlockPos(5, 1, 5), cog);
			designer.build()
				.load(PackedDesign.capture(level, blocks(level)), new BlockPos(4, 0, 6));
			designer.changed();
		})));
		VisualSmokeTestDesigner.carry(start + 5, () -> AllItems.BELT_CONNECTOR.asStack(2));
		// Where the two shafts and the two cogwheels are seen, as shares of the window
		double[][] shafts = {{0.265, 0.446}, {0.333, 0.533}};
		double[][] cogs = {{0.338, 0.402}, {0.406, 0.489}};
		VisualSmokeTestDesigner.point(start + 15, shafts[0][0], shafts[0][1]);
		STEPS.add(new Step(start + 20, () -> VisualSmokeTestDesigner.shot("packs_links")));
		VisualSmokeTestDesigner.click(start + 21, 0);
		VisualSmokeTestDesigner.point(start + 22, shafts[1][0], shafts[1][1]);
		STEPS.add(new Step(start + 30, () -> VisualSmokeTestDesigner.shot("packs_links_belt")));
		VisualSmokeTestDesigner.click(start + 31, 0);
		VisualSmokeTestDesigner.carry(start + 38, () -> new ItemStack(Items.CHAIN, 16));
		VisualSmokeTestDesigner.point(start + 39, cogs[0][0], cogs[0][1]);
		VisualSmokeTestDesigner.click(start + 42, 0);
		VisualSmokeTestDesigner.point(start + 43, cogs[1][0], cogs[1][1]);
		VisualSmokeTestDesigner.click(start + 50, 0);
		VisualSmokeTestDesigner.point(start + 51, cogs[0][0], cogs[0][1]);
		STEPS.add(new Step(start + 60, () -> VisualSmokeTestDesigner.shot("packs_links_chain")));
		VisualSmokeTestDesigner.click(start + 61, 0);
		VisualSmokeTestDesigner.point(start + 62, 0.95, 0.05);
		STEPS.add(new Step(start + 75, () -> VisualSmokeTestDesigner.shot("packs_linked")));
	}

	/** The same engine on the designer, with the other mods' blocks on it, whole and pointed at. */
	private static void designer(int start) {
		STEPS.add(new Step(start, () -> {
			Minecraft.getInstance().options.hideGui = false;
			view(10.5, 2.0, 6.0, 0, 30);
			VisualSmokeTestDesigner.withDesigner(designer -> {
				ServerLevel level = (ServerLevel) designer.getLevel();
				designer.build()
					.load(PackedDesign.capture(level, blocks(level)), new BlockPos(4, 0, 6));
				designer.changed();
			});
		}));
		VisualSmokeTestDesigner.open(start + 30);
		VisualSmokeTestDesigner.point(start + 40, 0.95, 0.05);
		STEPS.add(new Step(start + 140, () -> VisualSmokeTestDesigner.shot("packs_designer")));
	}

	private static BlockState modded(String id) {
		var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
		if (block == Blocks.AIR)
			CreateEngines.LOGGER.error("PACK SMOKE FAIL no block {}", id);
		return block.defaultBlockState();
	}

	/** What the packs are to carry, joined to the test engine: its motor goes, since a design may not hold one. */
	private static void addOns(ServerLevel level) {
		level.setBlock(origin.offset(TestEngine.MOTOR), Blocks.AIR.defaultBlockState(), 3);
		BlockState cog = modded("bits_n_bobs:small_flanged_cogwheel").setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		level.setBlock(origin.offset(COG), cog, 3);
		level.setBlock(origin.offset(FAR_COG), cog, 3);
		level.setBlock(origin.offset(FAR_COG.east()), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()), 3);
		BlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values())
			pipe = pipe.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), side.getAxis() == Direction.Axis.X);
		level.setBlock(origin.offset(PIPE), pipe, 2 | 16);
		BlockState vessel = modded("create_connected:fluid_vessel").setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X);
		level.setBlock(origin.offset(PIPE.east()), vessel, 3);
		level.setBlock(origin.offset(PIPE.east(2)), vessel, 3);
		BlockState silo = modded("create_connected:item_silo");
		level.setBlock(origin.offset(COG.east()), silo, 3);
		level.setBlock(origin.offset(COG.east()
			.above()), silo, 3);
	}

	private static void chain(ServerLevel level) {
		try {
			BitsChains.Loop loop = BitsChains.loop(level, List.of(origin.offset(COG), origin.offset(FAR_COG)), new ItemStack(Items.CHAIN));
			if (loop == null || !loop.place(level, true))
				CreateEngines.LOGGER.error("PACK SMOKE FAIL the chain did not go on");
		} catch (BitsChains.Refused e) {
			CreateEngines.LOGGER.error("PACK SMOKE FAIL {}", e.why()
				.getString());
		}
		IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, origin.offset(PIPE.east()), null);
		if (tank != null)
			tank.fill(new FluidStack(CEFluids.DIESEL.get()
				.getSource(), 9000), IFluidHandler.FluidAction.EXECUTE);
	}

	/** Everything that stands between the engine's corners. */
	private static List<BlockPos> blocks(ServerLevel level) {
		List<BlockPos> blocks = VisualSmokeTestScenes.engineBlocks(level);
		blocks.remove(origin.offset(TestEngine.STARTER_POWER));
		return blocks;
	}

	private static void pack(ServerLevel level) {
		List<BlockPos> blocks = blocks(level);
		PackRules.Result verdict = PackRules.check(level, blocks);
		CreateEngines.LOGGER.info("PACK SMOKE the designer says {} of {} blocks, at fault {}", verdict.reason(), blocks.size(),
			verdict.offenders());
		PackedDesign design = PackedDesign.capture(level, blocks);
		PACKS.clear();
		for (PackSize size : PackSize.values())
			setDown(level, design, size);
	}

	private static void lookAt(int size, double away, float yaw) {
		double wide = 7.0 / PackSize.values()[size].divisor();
		view(12 + size * 8 + wide / 2, 1.4, 2 + away, yaw, size == 0 ? 8 : 25);
	}

	/** What the server's own engines make of their superchargers, to set beside what this client was told. */
	private static void blowersOnTheServer(String stage, ServerLevel level) {
		for (BlockPos at : PACKS)
			if (level.getBlockEntity(at) instanceof PackedEngineBlockEntity pack && pack.engine() != null)
				for (var part : pack.engine()
					.level()
					.getBlockEntities())
					if (part instanceof SuperchargerBlockEntity blower)
						CreateEngines.LOGGER.info("PACK SOUND {} supercharger on the server: speed {}, overstressed {}, on an engine {}, boost {}",
							stage, blower.getSpeed(), blower.isOverStressed(), blower.onEngine(), blower.boost());
	}

	/** What this client has been told of the pack's turbo and supercharger. */
	private static CompoundTag blowing(PackedEngineBlockEntity pack) {
		var level = pack.getLevel();
		CompoundTag told = pack.getUpdateTag(level.registryAccess());
		CompoundTag blowing = new CompoundTag();
		for (String key : List.of("Spool", "Boost", "Blowing", "Blower", "BlowerBoost"))
			if (told.contains(key))
				blowing.put(key, told.get(key));
		return blowing;
	}

	/** Logs what each pack reports and is heard through, and which sounds have started since the last report. */
	private static void report(int tick, String stage) {
		STEPS.add(new Step(tick, () -> {
			var level = Minecraft.getInstance().level;
			for (BlockPos at : PACKS)
				if (level.getBlockEntity(at) instanceof PackedEngineBlockEntity pack)
					CreateEngines.LOGGER.info("PACK SOUND {} {}: state {}, turning {}, note {}, rpm {}, blowing {}", stage, pack.size(), pack.summary() == null
						? "none" : pack.summary()
							.state(), pack.turning(), EngineNoteSound.isPlayingFor(at), pack.summary() == null ? 0
							: pack.summary()
								.rpm(), blowing(pack));
			server(server -> blowersOnTheServer(stage, server.overworld()));
			CreateEngines.LOGGER.info("PACK SOUND {} started: {}", stage, Map.copyOf(VisualSmokeTestEffects.SOUNDS_PLAYED));
			VisualSmokeTestEffects.SOUNDS_PLAYED.clear();
		}));
	}
}
