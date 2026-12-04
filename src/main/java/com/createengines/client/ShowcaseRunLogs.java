package com.createengines.client;

import static com.createengines.client.ShowcaseRunWorks.*;
import static com.createengines.client.ShowcaseRunRover.*;
import static com.createengines.client.ShowcaseRunBuild.*;
import static com.createengines.client.ShowcaseRunCamera.*;
import static com.createengines.client.ShowcaseRunHooks.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.BankBuilderItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Development aid for the mod page's screenshots, off unless the {@code showcase} run is used (gradle
 * {@code runShowcase}): builds a handful of engines of different kinds on stone pads in a flat world, runs them, and
 * photographs each from several angles at 1920x1080, then once more at dusk. Pictures land in
 * {@code run/showcase/screenshots}; each engine's state is written to the log so a picture of a stalled engine can be
 * told from one of a running engine.
 */
/** The showcase's plumbing and engine log lines, split out of {@link ShowcaseRun} to keep it under its size cap. */
final class ShowcaseRunLogs {

	private ShowcaseRunLogs() {
	}

	static void logPlumbing(String when) {
		MinecraftServer server = Minecraft.getInstance()
			.getSingleplayerServer();
		if (server == null)
			return;
		server.execute(() -> {
			ServerLevel level = server.overworld();
			var fluid = net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK;
			StringBuilder out = new StringBuilder();
			for (var entry : java.util.Map.of("refinery stock", refineryStockTank == null ? BlockPos.ZERO : refineryStockTank,
				"refinery product", refineryProductTank == null ? BlockPos.ZERO : refineryProductTank, "service diesel stock",
				serviceStockTank == null ? BlockPos.ZERO : serviceStockTank, "service engine tank",
				serviceEngineTank == null ? BlockPos.ZERO : serviceEngineTank)
				.entrySet()) {
				var handler = level.getCapability(fluid, entry.getValue(), Direction.UP);
				out.append(entry.getKey())
					.append(' ')
					.append(handler == null ? "no tank" : handler.getFluidInTank(0)
						.getAmount() + " mB")
					.append("; ");
			}
			if (servicePan != null && level.getBlockEntity(servicePan) instanceof com.createengines.content.sump.SumpBlockEntity sump)
				out.append("pan oil ")
					.append(sump.tank()
						.getFluidAmount())
					.append(", used ")
					.append(sump.usedTank()
						.getFluidAmount())
					.append("; ");
			if (serviceBasin != null) {
				var basin = level.getCapability(fluid, serviceBasin, Direction.UP);
				out.append("basin ")
					.append(basin == null ? "none" : basinTanks(basin))
					.append("; ");
				if (level.getBlockEntity(serviceBasin.above(2)) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity mixer)
					out.append("mixer ")
						.append(mixer.getSpeed())
						.append(" rpm; ");
				for (BlockPos link : new BlockPos[] { serviceBasin.offset(2, 1, 0), serviceBasin.offset(1, 1, 0),
					serviceBasin.offset(1, 2, 0) })
					if (level.getBlockEntity(link) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic)
						out.append("link ")
							.append(link.subtract(serviceBasin)
								.toShortString())
							.append(' ')
							.append(kinetic.getSpeed())
							.append(kinetic.isOverStressed() ? " overstressed" : "")
							.append("; ");
			}
			for (BlockPos head : SERVICE_HEADS)
				if (level.getBlockEntity(head) instanceof CylinderHeadBlockEntity be)
					out.append("head fuel ")
						.append(be.tank()
							.getFluidAmount())
						.append(' ');
			if (refineryFeed != null && level.getBlockEntity(refineryFeed) instanceof com.createengines.content.refinery.ColumnPortBlockEntity port) {
				out.append("; column feed ")
					.append(port.feedTank()
						.getFluidAmount())
					.append(", product ")
					.append(port.productTank()
						.getFluidAmount())
					.append(", catalyst ")
					.append(port.heldCatalyst());
				out.append(", limit ")
					.append(port.limit())
					.append(", heat ")
					.append(port.heat())
					.append(", formed ")
					.append(port.shape()
						.formed());
			}
			for (BlockPos pos : PUMPS)
				if (level.getBlockEntity(pos) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic)
					out.append(String.format(Locale.ROOT, "pump %d,%d,%d %.0f rpm; ", pos.getX(), pos.getY(), pos.getZ(), kinetic.getSpeed()));
			for (BlockPos pos : new BlockPos[] { refineryBarrel, serviceBarrel })
				if (pos != null && level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity barrel)
					out.append("barrel ")
						.append(pos.toShortString())
						.append(" slot0 ")
						.append(barrel.getItem(0))
						.append(" slot1 ")
						.append(barrel.getItem(1))
						.append("; ");
			if (serviceBasin != null) {
				var items = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, serviceBasin, Direction.UP);
				if (items != null)
					for (int slot = 0; slot < items.getSlots(); slot++)
						if (!items.getStackInSlot(slot)
							.isEmpty())
							out.append("basin item ")
								.append(items.getStackInSlot(slot))
								.append("; ");
			}
			for (BlockPos pos : new BlockPos[] { refineryBarrel, serviceBarrel })
				if (pos != null)
					for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
						new net.minecraft.world.phys.AABB(pos).inflate(4)))
						out.append("item entity ")
							.append(item.getItem())
							.append(" at ")
							.append(item.blockPosition()
								.subtract(pos)
								.toShortString())
							.append("; ");
			if (refineryFeed != null)
				out.append("reboiler funnel state ")
					.append(level.getBlockState(refineryFeed.west()))
					.append("; ");
			if (!out.isEmpty())
				CreateEngines.LOGGER.info("Showcase plumbing {}: {}", when, out);
		});
	}

	static void logEngines(String when) {
		logPlumbing(when);
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null)
			return;
		for (ShowcaseRun.Scene scene : ShowcaseRun.SCENES) {
			if (scene.crank() == null)
				continue;
			BlockPos crank = ShowcaseRun.pad(scene.bay()).offset(scene.crank());
			if (minecraft.level.getBlockEntity(crank) instanceof CrankshaftBlockEntity be)
				CreateEngines.LOGGER.info("Showcase {} {}: {}", scene.name(), when, be.summary());
			else
				CreateEngines.LOGGER.info("Showcase {} {}: no crankshaft at {}", scene.name(), when, crank);
			// The factory's transmission: its setting (15 is auto) and how fast its shaft turns, to tell a stalled row from a slow one
			if (scene.name().equals("factory") && minecraft.level.getBlockEntity(ShowcaseRun.pad(scene.bay()).offset(0, ShowcaseRun.CY, ShowcaseRun.CZ))
				instanceof com.createengines.content.transmission.TransmissionBlockEntity box)
				CreateEngines.LOGGER.info("Showcase factory transmission {}: setting {}, shaft {} rpm", when, box.panel.getValue(),
					box.getSpeed());
		}
	}
}
