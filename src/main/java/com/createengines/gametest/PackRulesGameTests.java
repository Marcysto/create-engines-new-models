package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackRules.Reason;
import com.createengines.content.pack.PackRules.Role;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): what the bench accepts to pack. One engine and nothing else is accepted; a
 * design with no engine, a coupled pair, two engines, a motor or a loose block is refused with the reason and the blocks at
 * fault. The designs are built in the test area and read as a design level would be: every block that is not air.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackRulesGameTests {

	private static final BlockPos SHAFT_END = new BlockPos(5, 2, 2);

	/** The test engine as a design: the creative motor that cranks it in the world is not part of an engine. */
	private static void design(GameTestHelper helper, BlockPos at) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(at), true);
		helper.setBlock(at.offset(TestEngine.MOTOR), Blocks.AIR);
	}

	/** Every block that is not air in a box of the test area, as the bench would list a design. */
	private static List<BlockPos> blocks(GameTestHelper helper, BlockPos from, BlockPos to) {
		List<BlockPos> found = new ArrayList<>();
		for (int x = from.getX(); x <= to.getX(); x++)
			for (int y = from.getY(); y <= to.getY(); y++)
				for (int z = from.getZ(); z <= to.getZ(); z++)
					// The template's wall is not part of the design
					if (!helper.getBlockState(new BlockPos(x, y, z))
						.isAir() && !helper.getBlockState(new BlockPos(x, y, z))
							.is(Blocks.BARRIER))
						found.add(helper.absolutePos(new BlockPos(x, y, z)));
		return found;
	}

	private static PackRules.Result check(GameTestHelper helper) {
		return PackRules.check(helper.getLevel(), blocks(helper, new BlockPos(0, 1, 0), new BlockPos(7, 6, 6)));
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aSingleEngineIsAccepted(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		PackRules.Result result = check(helper);
		helper.assertTrue(result.accepted(), "One engine and its own parts pack: " + result.reason() + " " + result.offenders());
		helper.assertTrue(result.layout() != null && result.layout()
			.cylinders()
			.size() == 1, "The scanner's engine comes with the verdict");
		helper.assertTrue(result.roles()
			.get(helper.absolutePos(TestEngine.CYLINDER)) == Role.ENGINE, "A cylinder is the engine's own");
		helper.assertTrue(result.roles()
			.get(helper.absolutePos(SHAFT_END)) == Role.ENGINE, "The cogwheel the crank line ends in is the engine's own");
		helper.assertTrue(result.roles()
			.get(helper.absolutePos(new BlockPos(5, 3, 3))) == Role.DRIVE, "The cam's large cogwheel is on the drive line");
		helper.assertTrue(result.roles()
			.get(helper.absolutePos(new BlockPos(6, 3, 3))) == Role.DRIVE, "and so is the chain drive beside it");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aDesignWithNoEngineIsRefused(GameTestHelper helper) {
		helper.setBlock(new BlockPos(2, 2, 2), AllBlocks.SHAFT.getDefaultState());
		helper.setBlock(new BlockPos(3, 2, 2), AllBlocks.COGWHEEL.getDefaultState());
		PackRules.Result result = check(helper);
		helper.assertTrue(result.reason() == Reason.NO_ENGINE, "Shafts are not an engine: " + result.reason());
		helper.assertTrue(PackRules.check(helper.getLevel(), List.of())
			.reason() == Reason.NO_ENGINE, "An empty design is not an engine either");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aMotorInTheDesignIsRefusedAndNamed(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		// The creative motor on the cogwheel is a generator on the engine's drive line
		BlockPos motor = SHAFT_END.above();
		helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.UP));
		PackRules.Result result = check(helper);
		helper.assertTrue(result.reason() == Reason.REFUSED_BLOCKS, "A motor never packs: " + result.reason());
		helper.assertTrue(result.offenders()
			.equals(java.util.Set.of(helper.absolutePos(motor))), "Only the motor is named: " + result.offenders());
		helper.assertTrue(result.roles()
			.get(helper.absolutePos(motor)) == Role.REFUSED, "and it is marked refused");
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aLooseBlockIsRefusedAndNamedButOneTouchingTheEngineIsCarried(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		BlockPos carried = new BlockPos(6, 2, 2);
		BlockPos loose = new BlockPos(7, 5, 5);
		helper.setBlock(carried, Blocks.CHEST);
		PackRules.Result result = check(helper);
		helper.assertTrue(result.accepted(), "A block touching the drive line is carried: " + result.reason() + " " + result.offenders());
		helper.assertTrue(result.roles()
			.get(helper.absolutePos(carried)) == Role.CARRIED, "and carried it is");

		helper.setBlock(loose, Blocks.CHEST);
		result = check(helper);
		helper.assertTrue(result.reason() == Reason.LOOSE_BLOCKS, "A block beside nothing is loose: " + result.reason());
		helper.assertTrue(result.offenders()
			.equals(java.util.Set.of(helper.absolutePos(loose))), "and is the one named: " + result.offenders());
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aBlockTwoStepsFromTheEngineIsLoose(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		// Carried blocks are one step from a part with a job: a chain of them does not grow the engine
		helper.setBlock(new BlockPos(6, 2, 2), Blocks.CHEST);
		helper.setBlock(new BlockPos(7, 2, 2), Blocks.CHEST);
		PackRules.Result result = check(helper);
		helper.assertTrue(result.reason() == Reason.LOOSE_BLOCKS, "The second chest is loose: " + result.reason());
		helper.assertTrue(result.offenders()
			.equals(java.util.Set.of(helper.absolutePos(new BlockPos(7, 2, 2)))), "Only it is named: " + result.offenders());
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aCoupledPairIsRefused(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		TestEngine.addCoupledLine(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		PackRules.Result result = check(helper);
		helper.assertTrue(result.reason() == Reason.COUPLED_LINES, "Two crank lines geared 1:1 are one coupled engine: " + result.reason());
		helper.succeed();
	}

	@GameTest(template = "empty_large", batch = "pack-rules")
	public static void twoSeparateEnginesAreRefused(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		BlockPos second = new BlockPos(0, 0, 12);
		design(helper, second);
		List<BlockPos> both = blocks(helper, new BlockPos(0, 1, 0), new BlockPos(7, 6, 6));
		both.addAll(blocks(helper, new BlockPos(0, 1, 12), new BlockPos(7, 6, 18)));
		PackRules.Result result = PackRules.check(helper.getLevel(), both);
		helper.assertTrue(result.reason() == Reason.SEVERAL_ENGINES, "A pack holds one engine: " + result.reason());
		helper.assertTrue(!result.offenders()
			.isEmpty() && result.offenders()
				.stream()
				.allMatch(pos -> pos.getZ() >= helper.absolutePos(second).getZ()), "The second engine's blocks are named: " + result.offenders());
		helper.succeed();
	}

	@GameTest(template = "empty", batch = "pack-rules")
	public static void aPipeToTheHeadIsOnTheFluidLine(GameTestHelper helper) {
		design(helper, BlockPos.ZERO);
		BlockPos pipe = TestEngine.HEAD.above();
		helper.setBlock(pipe, AllBlocks.FLUID_PIPE.getDefaultState());
		PackRules.Result result = check(helper);
		helper.assertTrue(result.accepted(), "A pipe on a head is part of the build: " + result.reason() + " " + result.offenders());
		Role role = result.roles()
			.get(helper.absolutePos(pipe));
		helper.assertTrue(role == Role.FLUID || role == Role.CARRIED, "The pipe is joined to the engine: " + role);
		helper.succeed();
	}
}
