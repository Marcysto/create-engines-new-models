package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.blueprint.BlueprintBuilder;
import com.createengines.content.blueprint.EngineFittings;
import com.createengines.content.blueprint.BlueprintRecorder;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.blueprint.Blueprint;
import com.createengines.engine.blueprint.BlueprintCodec;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.engine.sim.Wear;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A blueprint carries the light or heavy connecting rod and the gasket fitted in an engine, and a build fits and charges them. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlueprintFittingsGameTests {

	private static final BlockPos SITE = new BlockPos(20, 2, 2);

	/** The test engine with a light rod and a copper gasket fitted, recorded. */
	private static RecordedBlueprint fitted(GameTestHelper helper) throws BlueprintException {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((CylinderBlockEntity) helper.getBlockEntity(TestEngine.CYLINDER)).setRodKind(Wear.Rod.LIGHT);
		((CylinderHeadBlockEntity) helper.getBlockEntity(TestEngine.HEAD)).fit(Wear.Gasket.COPPER);
		BlueprintRecorder.Result result = BlueprintRecorder.record(helper.getLevel(), helper.absolutePos(TestEngine.HEAD), "Fitted", "t");
		if (!result.ok())
			helper.fail("recording failed: " + result.failure());
		return new RecordedBlueprint(BlueprintCodec.encode(result.blueprint()), "Fitted", result.blueprint()
			.parts()
			.size());
	}

	@GameTest(template = "empty_large")
	public static void aRecordingKeepsTheRodAndGasketFitted(GameTestHelper helper) throws BlueprintException {
		Blueprint blueprint = BlueprintCodec.decode(fitted(helper).text());
		boolean rod = false, gasket = false;
		for (Blueprint.Part part : blueprint.parts()) {
			if (Integer.valueOf(Wear.Rod.LIGHT.ordinal())
				.equals(part.dials()
					.get(EngineFittings.ROD)))
				rod = true;
			if (Integer.valueOf(Wear.Gasket.COPPER.ordinal() + 1)
				.equals(part.dials()
					.get(EngineFittings.GASKET)))
				gasket = true;
		}
		if (!rod || !gasket)
			helper.fail("the recording lost a fitting: rod " + rod + ", gasket " + gasket);
		helper.succeed();
	}

	@GameTest(template = "empty_large")
	public static void aBuildFitsTheRodAndGasketItWasRecordedWith(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = fitted(helper);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
		BlueprintBuilder.Result result = BlueprintBuilder.build(player, helper.getLevel(), helper.absolutePos(SITE), recorded);
		if (result.status() != BlueprintBuilder.Status.BUILT)
			helper.fail("building gave " + result);
		var cylinder = helper.getLevel()
			.getBlockEntity(helper.absolutePos(SITE.offset(TestEngine.CYLINDER.subtract(TestEngine.PRIMARY))));
		var head = helper.getLevel()
			.getBlockEntity(helper.absolutePos(SITE.offset(TestEngine.HEAD.subtract(TestEngine.PRIMARY))));
		if (!(cylinder instanceof CylinderBlockEntity c) || c.rodKind() != Wear.Rod.LIGHT)
			helper.fail("the built cylinder did not get its light rod");
		if (!(head instanceof CylinderHeadBlockEntity h) || h.gasket() != Wear.Gasket.COPPER)
			helper.fail("the built head did not get its copper gasket");
		helper.succeed();
	}

	@GameTest(template = "empty_large")
	public static void aSurvivalBuildPaysForTheRodAndGasketAndNotForAStandardRod(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = fitted(helper);
		Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		for (Blueprint.Part part : BlueprintCodec.decode(recorded.text())
			.parts())
			for (ItemStack stack : EngineFittings.cost(BlueprintBuilder.stateOf(part), part.dials()))
				player.getInventory()
					.add(stack.copy());
		BlueprintBuilder.Result result = BlueprintBuilder.build(player, helper.getLevel(), helper.absolutePos(SITE), recorded);
		if (result.status() != BlueprintBuilder.Status.BUILT)
			helper.fail("with exactly the parts it costs the build gave " + result);
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (!player.getInventory()
				.getItem(slot)
				.isEmpty())
				helper.fail("a part was left over: " + player.getInventory()
					.getItem(slot));
		helper.succeed();
	}
}
