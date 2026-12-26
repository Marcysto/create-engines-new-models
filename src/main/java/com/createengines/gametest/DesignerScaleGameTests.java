package com.createengines.gametest;

import static com.createengines.gametest.DesignerEditorGameTests.designer;
import static com.createengines.gametest.DesignerEditorGameTests.loadFuelled;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerRun;
import com.createengines.engine.blueprint.BlueprintException;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The benchtop designer under {@code power.rpmScale}: its figures are the shaft's, and the engine it runs is the same one. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerScaleGameTests {

	/**
	 * A build rated at 1 and then, with no change to it, at 2 with Create's limit doubled: it is rated afresh in shaft speeds
	 * twice as fast for the same SU, and worked flat out its block gets as hot and keeps as much.
	 */
	@GameTest(template = "empty_large", batch = "rpm-scale-designer", timeoutTicks = 1600)
	public static void aChangedScaleRatesTheBuildAgainInShaftSpeeds(GameTestHelper helper) throws BlueprintException {
		int originalMax = AllConfigs.server().kinetics.maxRotationSpeed.get();
		double originalScale = CEConfig.RPM_SCALE.get();
		AllConfigs.server().kinetics.maxRotationSpeed.set(256);
		GameTestConfig.save(CEConfig.RPM_SCALE, 1.0);
		Runnable restore = () -> {
			AllConfigs.server().kinetics.maxRotationSpeed.set(originalMax);
			GameTestConfig.save(CEConfig.RPM_SCALE, originalScale);
		};
		// Also should the test run out of time
		helper.runAtTickTime(1590, restore);
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, BlueprintRigs.recordedTestEngineSmall(helper));
		EveryTick.run(helper, designer::watch);
		DesignerRun[] before = new DesignerRun[1];
		helper.startSequence()
			.thenWaitUntil(() -> allRun(helper, designer))
			.thenExecute(() -> {
				before[0] = run(designer);
				AllConfigs.server().kinetics.maxRotationSpeed.set(512);
				GameTestConfig.save(CEConfig.RPM_SCALE, 2.0);
			})
			.thenWaitUntil(() -> {
				allRun(helper, designer);
				helper.assertTrue(run(designer).figures()
					.powerRpm() > 1.5 * before[0].figures()
						.powerRpm(),
					"It is rated again: " + run(designer).figures());
			})
			.thenExecute(() -> {
				restore.run();
				DesignerRun was = before[0], is = run(designer);
				helper.assertTrue(is.figures()
					.powerRpm() == 2 * was.figures()
						.powerRpm(),
					"at twice the shaft speed: " + was.figures() + ", " + is.figures());
				helper.assertTrue(Math.abs(is.figures()
					.peakPower() / was.figures()
						.peakPower() - 1) < 0.02,
					"for the same SU: " + was.figures() + ", " + is.figures());
				helper.assertTrue(Math.abs(is.held() - was.held()) < 0.01 && Math.abs(is.temperature() - was.temperature()) < 0.01,
					"and the same heat flat out: " + was.held() + " at " + was.temperature() + ", " + is.held() + " at " + is.temperature());
			})
			.thenSucceed();
	}

	private static DesignerRun run(BenchtopDesignerBlockEntity designer) {
		return designer.report()
			.run(designer.packSize()
				.ordinal());
	}

	private static void allRun(GameTestHelper helper, BenchtopDesignerBlockEntity designer) {
		for (PackSize size : PackSize.values())
			helper.assertTrue(designer.report()
				.run(size.ordinal())
				.figures() != null, "Every size is run");
	}
}
