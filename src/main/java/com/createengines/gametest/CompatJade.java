package com.createengines.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.api.EngineApi;
import com.createengines.compat.jade.EngineJadeProvider;
import com.createengines.compat.jade.EngineTooltip;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import snownee.jade.impl.WailaCommonRegistration;

/** The only GameTest class that names Jade's types, so the tests load without it. */
final class CompatJade {

	private CompatJade() {
	}

	static void judge(GameTestHelper helper) {
		Map<String, String> results = new LinkedHashMap<>();

		List<String> silent = new ArrayList<>();
		BlockPos at = new BlockPos(7, 2, 4);
		for (Block block : List.of(CEBlocks.CRANKSHAFT.get(), CEBlocks.CYLINDER.get(), CEBlocks.CYLINDER_HEAD.get(),
			CEBlocks.ROTOR_HOUSING.get())) {
			helper.setBlock(at, block.defaultBlockState());
			if (!WailaCommonRegistration.instance()
				.getBlockNBTProviders(block, helper.getBlockEntity(at))
				.contains(EngineJadeProvider.INSTANCE))
				silent.add(block.getDescriptionId());
		}
		results.put("jade.engine-blocks", silent.isEmpty() ? null : "Jade has no engine overlay for " + silent);

		// What the overlay would say about the running engine, by the words' translation keys
		CompoundTag data = new CompoundTag();
		EngineApi.viewAt(helper.getLevel(), helper.absolutePos(TestEngine.PRIMARY))
			.ifPresent(view -> data.put(EngineTooltip.KEY, EngineTooltip.write(view)));
		String lines = EngineTooltip.lines(data)
			.toString();
		helper.assertTrue(lines.contains("goggles.state.running"), "the engine is running for the overlay to read: " + lines);
		results.put("jade.speed", lines.contains("goggles.rpm") ? null : "the overlay does not show an engine's speed");
		results.put("jade.temperature", lines.contains("temperature") ? null
			: "the overlay does not show an engine's temperature");
		results.put("jade.load", lines.contains("load") ? null : "the overlay does not show an engine's load");
		results.put("jade.oil", lines.contains("oil") ? null : "the overlay does not show the condition of an engine's oil");

		BlockPos battery = new BlockPos(7, 2, 3);
		BlockPos sump = new BlockPos(7, 2, 2);
		BlockPos transmission = new BlockPos(7, 2, 1);
		helper.setBlock(battery, CEBlocks.BATTERY.getDefaultState());
		helper.setBlock(sump, CEBlocks.SUMP.getDefaultState());
		helper.setBlock(transmission, CEBlocks.TRANSMISSION.getDefaultState());
		// Jade shows energy and fluids of its own accord for any block that offers them
		results.put("jade.battery", helper.getLevel()
			.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(battery), Direction.UP) != null ? null
				: "a battery offers no energy for Jade to show");
		results.put("jade.sump", helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(sump), Direction.UP) != null ? null
				: "a sump offers no fluid for Jade to show");
		boolean gear = WailaCommonRegistration.instance()
			.getBlockNBTProviders(CEBlocks.TRANSMISSION.get(), helper.getBlockEntity(transmission))
			.stream()
			.anyMatch(provider -> provider.getUid()
				.getNamespace()
				.equals(EngineJadeProvider.UID.getNamespace()));
		results.put("jade.transmission", gear ? null : "Jade shows nothing about a transmission's gear");
		CompatChecks.settleAll(helper, results);
	}
}
