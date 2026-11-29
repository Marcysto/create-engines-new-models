package com.createengines.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The check of a whole engine taken onto a moving structure. {@link SableTestSupport} alone names Sable's types, so this
 * loads without the mod.
 */
final class CompatStructure {

	private CompatStructure() {
	}

	static void judge(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(10, 2, 10));
		TestEngine.build(level, origin, true);
		helper.runAtTickTime(5, () -> {
			var held = SableTestSupport.assemble(level, origin, origin.offset(6, 4, 3), origin.getY());
			BlockPos crankAt = SableTestSupport.find(level, held, CEBlocks.CRANKSHAFT.get());
			BlockPos cylinderAt = SableTestSupport.find(level, held, CEBlocks.CYLINDER.get());
			BlockPos headAt = SableTestSupport.find(level, held, CEBlocks.CYLINDER_HEAD.get());
			BlockPos powerAt = SableTestSupport.find(level, held, Blocks.REDSTONE_BLOCK);
			helper.assertTrue(crankAt != null && cylinderAt != null && headAt != null && powerAt != null,
				"the engine moved into the structure: " + SableTestSupport.contents(level, held));

			List<String> lost = new ArrayList<>();
			BlockState cylinder = level.getBlockState(cylinderAt);
			if (!cylinder.getValue(CylinderBlock.HAS_PISTON) || !cylinder.getValue(CylinderBlock.HAS_ROD))
				lost.add("the cylinder arrived as " + cylinder);
			if (!(level.getBlockEntity(headAt) instanceof CylinderHeadBlockEntity head) || head.tank()
				.getFluidAmount() == 0)
				lost.add("the head arrived without its fuel");
			List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class,
				AABB.encapsulatingFullBlocks(origin, origin.offset(6, 4, 3))
					.inflate(4));
			if (!dropped.isEmpty())
				lost.add("it dropped " + dropped.stream()
					.map(item -> item.getItem()
						.toString())
					.toList());

			helper.runAtTickTime(300, () -> level.removeBlock(powerAt, false));
			helper.runAtTickTime(700, () -> {
				Map<String, String> results = new LinkedHashMap<>();
				results.put("aeronautics.intact", lost.isEmpty() ? null : String.join("; ", lost));
				var crank = level.getBlockEntity(crankAt) instanceof CrankshaftBlockEntity found ? found : null;
				boolean running = crank != null && crank.summary() != null && crank.summary()
					.state() == EngineState.RUNNING;
				results.put("aeronautics.runs", running ? null : "an engine does not run on a moving structure ("
					+ (crank == null || crank.summary() == null ? "no engine" : crank.summary()
						.state())
					+ ")");
				CompatChecks.settleAll(helper, results);
			});
		});
	}
}
