package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.EngineState;
import com.createengines.engine.WearKeeper;
import com.createengines.registry.CESounds;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What goes wrong in a packed engine is told outside it (benchtop designer, docs/ROADMAP-3.0.md): one that water has stopped says so
 * and falls silent, and a part that fails stops its cylinder, is heard in the world and is gone from the miniature.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackFaultGameTests {

	private static final String FAILS = "pack-fault-rod";
	private static Consumer<PlayLevelSoundEvent.AtPosition> listener;

	@AfterBatch(batch = FAILS)
	public static void restoreTheWearMode(ServerLevel level) {
		WearKeeper.roller = null;
		GameTestConfig.wearMode(false);
		if (listener != null)
			NeoForge.EVENT_BUS.unregister(listener);
		listener = null;
	}

	@GameTest(template = "empty_large", batch = "pack-fault", timeoutTicks = 700)
	public static void aDrownedPackSaysSoAndRunsAgainOnceDry(GameTestHelper helper) {
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackedEngineGameTests.design(helper), PackSize.HALF);
		BlockPos at = pack.getBlockPos();
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(pack.summary() != null && pack.summary()
				.state() == EngineState.RUNNING, "It runs dry");
			flood(helper, at, true);
		});
		helper.runAfterDelay(170, () -> {
			helper.assertTrue(pack.summary()
				.state() == EngineState.STALLED && pack.turning() == 0, "Under water a client is told of a stopped engine, not one still running: "
					+ pack.summary()
						.state());
			helper.assertTrue(pack.summary()
				.cause() == Diagnosis.Cause.WATER, "and why: " + pack.summary()
					.cause());
			flood(helper, at, false);
		});
		helper.runAfterDelay(400, () -> {
			helper.assertTrue(pack.summary()
				.state() == EngineState.RUNNING && pack.turning() != 0, "Dry again, it runs again: " + pack.summary()
					.state());
			helper.succeed();
		});
	}

	private static void flood(GameTestHelper helper, BlockPos at, boolean wet) {
		helper.getLevel()
			.setBlock(at, helper.getLevel()
				.getBlockState(at)
				.setValue(ProperWaterloggedBlock.WATERLOGGED, wet), 3);
	}

	@GameTest(template = "empty_large", batch = FAILS, timeoutTicks = 600)
	public static void aRodThrownInAPackStopsItsCylinderAndIsHeard(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		PackedEngineBlockEntity pack = PackUnpackGameTests.runningPack(helper, PackedEngineGameTests.design(helper), PackSize.HALF);
		List<Vec3> heard = new ArrayList<>();
		listener = event -> {
			if (event.getSound() != null && event.getSound()
				.value() == CESounds.ROD_THROWN.get())
				heard.add(event.getPosition());
		};
		NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayLevelSoundEvent.AtPosition.class, listener);
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(pack.summary() != null && pack.summary()
				.firing() == 1, "Its one cylinder fires");
			CylinderBlockEntity cylinder = cylinder(pack);
			cylinder.addWear(0, 0.99);
			WearKeeper.roller = () -> 0;
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(pack.engine() != null && cylinder(pack).thrown(), "A worn-out rod lets go");
			helper.assertTrue(pack.summary()
				.firing() == 0 && pack.summary()
					.failures() != 0, "Its cylinder fires no more, and the goggles know: firing " + pack.summary()
						.firing() + ", failures " + pack.summary()
							.failures());
			helper.assertTrue(heard.size() == 1, "The bang is heard in the world once: " + heard);
			helper.assertTrue(heard.get(0)
				.distanceTo(Vec3.atCenterOf(pack.getBlockPos())) < 6, "at the pack, not at the design's far-off cell: " + heard);
			boolean rodSeen = pack.view()
				.seen()
				.entries()
				.stream()
				.anyMatch(entry -> entry.state()
					.getBlock() instanceof CylinderBlock && entry.state()
						.getValue(CylinderBlock.HAS_ROD));
			helper.assertTrue(!rodSeen, "The miniature shows the cylinder without its rod");
		});
	}

	private static CylinderBlockEntity cylinder(PackedEngineBlockEntity pack) {
		for (var entity : pack.engine()
			.level()
			.getBlockEntities())
			if (entity instanceof CylinderBlockEntity cylinder)
				return cylinder;
		throw new AssertionError("No cylinder in the pack");
	}
}
