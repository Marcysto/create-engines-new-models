package example.opposed;

import java.util.Optional;

import com.createengines.api.EngineApi;
import com.createengines.api.EngineStatus;
import com.createengines.api.EngineView;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Builds an opposed-piston engine out of the registry and Create's blocks, in a game with Create: Engine Engineer loaded as an
 * ordinary jar, and looks at it through the public API and Create's own network figures.
 *
 * <p>The engine: two crankshafts along x, two blocks apart, geared together by three cogwheels at one end, an Opposed Cylinder
 * between their throws, an oil pan under one and a starter, driven by a creative motor, under the other.
 */
@GameTestHolder(OpposedAddon.ID)
@PrefixGameTestTemplate(false)
public class OpposedGameTests {

	private static final BlockPos CRANK = new BlockPos(1, 2, 2);
	private static final BlockPos FAR_CRANK = new BlockPos(1, 2, 4);
	private static final BlockPos CYLINDER = new BlockPos(2, 2, 3);
	private static final BlockPos SUMP = new BlockPos(1, 1, 4);
	private static final BlockPos STARTER_POWER = new BlockPos(0, 1, 2);
	/** When the starter lets go, and when the engine is judged. */
	private static final int RELEASE = 200;
	private static final int JUDGE = 600;

	private static Block engines(String path) {
		return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create_engines", path));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState state(Block block, String name, String value) {
		BlockState state = block.defaultBlockState();
		Property property = block.getStateDefinition()
			.getProperty(name);
		return state.setValue(property, (Comparable) property.getValue(value)
			.orElseThrow());
	}

	private static void fill(GameTestHelper helper, BlockPos pos, String fluid, int mb) {
		IFluidHandler handler = helper.getLevel()
			.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), null);
		handler.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("create_engines", fluid)), mb),
			IFluidHandler.FluidAction.EXECUTE);
	}

	private static void build(GameTestHelper helper, int diesel) {
		Level level = helper.getLevel();
		java.util.function.BiConsumer<BlockPos, BlockState> set =
			(pos, s) -> level.setBlock(helper.absolutePos(pos), s, Block.UPDATE_ALL);
		for (int z = 2; z <= 4; z += 2) {
			set.accept(new BlockPos(1, 2, z), state(engines("crankshaft"), "axis", "x"));
			set.accept(new BlockPos(2, 2, z), state(engines("crank_throw"), "axis", "x"));
			set.accept(new BlockPos(3, 2, z), state(engines("crankshaft"), "axis", "x"));
		}
		for (int z = 2; z <= 4; z++)
			set.accept(new BlockPos(0, 2, z), AllBlocks.COGWHEEL.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		set.accept(CYLINDER, OpposedAddon.CYLINDER.get()
			.defaultBlockState()
			.setValue(OpposedCylinderBlock.AXIS, Direction.Axis.Z));
		set.accept(SUMP, engines("sump").defaultBlockState());
		set.accept(new BlockPos(1, 1, 2), state(engines("starter"), "facing", "up"));
		set.accept(new BlockPos(1, 0, 2), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.UP));
		set.accept(STARTER_POWER, Blocks.REDSTONE_BLOCK.defaultBlockState());
		((CreativeMotorBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(1, 0, 2)))).generatedSpeed.setValue(80);

		fill(helper, SUMP, "engine_oil", 1000);
		if (diesel > 0)
			fill(helper, CYLINDER, "diesel", diesel);
		helper.runAtTickTime(RELEASE, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
	}

	private static Optional<EngineView> view(GameTestHelper helper) {
		return EngineApi.viewAt(helper.getLevel(), helper.absolutePos(CRANK));
	}

	/** The stress capacity the engine offers its network, which it publishes from whichever of its crankshafts hosts it. */
	private static float capacity(GameTestHelper helper) {
		float most = 0;
		for (BlockPos pos : new BlockPos[] { CRANK, FAR_CRANK })
			if (helper.getLevel()
				.getBlockEntity(helper.absolutePos(pos)) instanceof KineticBlockEntity crank)
				most = Math.max(most, crank.calculateAddedStressCapacity());
		return most;
	}

	private static int diesel(GameTestHelper helper) {
		return ((OpposedCylinderBlockEntity) helper.getLevel()
			.getBlockEntity(helper.absolutePos(CYLINDER))).getFluidInTank(0)
				.getAmount();
	}

	@GameTest(template = "empty", timeoutTicks = JUDGE + 100)
	public static void aFuelledEngineRunsByItselfAndOffersStressCapacity(GameTestHelper helper) {
		build(helper, 1000);
		helper.runAtTickTime(JUDGE, () -> {
			EngineView engine = view(helper).orElseThrow();
			helper.assertTrue(engine.status() == EngineStatus.RUNNING, "running with the starter let go: " + engine);
			helper.assertTrue(engine.rpm() > 0, "turning: " + engine);
			helper.assertTrue(!engine.health()
				.equals("failing"), "an engine with no cylinders of the mod's is not an unbuilt one: " + engine);
			helper.assertTrue(capacity(helper) > 0, "the dynamometer rates the addon's cylinder: " + capacity(helper) + " " + engine);
			helper.assertTrue(diesel(helper) < 1000, "it burns what is in its tank: " + diesel(helper));
			OpposedAddon.LOGGER.info("opposed engine: {} capacity {} diesel left {}", engine, capacity(helper), diesel(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = JUDGE + 100)
	public static void aDryEngineNeitherRunsNorOffersCapacity(GameTestHelper helper) {
		build(helper, 0);
		helper.runAtTickTime(JUDGE, () -> {
			EngineView engine = view(helper).orElseThrow();
			helper.assertTrue(engine.status() != EngineStatus.RUNNING, "nothing to burn: " + engine);
			helper.assertTrue(capacity(helper) == 0, "no capacity from a dry cylinder: " + capacity(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void breakingTheCylinderTakesItOffTheCrank(GameTestHelper helper) {
		build(helper, 1000);
		// The crankshaft's goggles list a line from each added source: one cylinder, one line
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(view(helper).isPresent(), "an engine of two bare cranks and the addon's cylinder");
			helper.assertTrue(((IFluidHandler) helper.getLevel()
				.getBlockEntity(helper.absolutePos(CYLINDER))).getFluidInTank(0)
					.getAmount() < 1000, "cranked, so the cylinder on the crank has injected");
			helper.setBlock(CYLINDER, Blocks.AIR);
		});
		// Time for the engine to be rated again, a speed a tick
		helper.runAtTickTime(250, () -> {
			EngineView engine = view(helper).orElseThrow();
			helper.assertTrue(engine.availableTorque() == 0, "nothing left to make torque: " + engine);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 20)
	public static void theTankTakesTheModsDieselAndNothingElse(GameTestHelper helper) {
		helper.setBlock(CYLINDER, OpposedAddon.CYLINDER.get()
			.defaultBlockState());
		fill(helper, CYLINDER, "engine_oil", 100);
		helper.assertTrue(diesel(helper) == 0, "oil is refused");
		fill(helper, CYLINDER, "diesel", 5000);
		helper.assertTrue(diesel(helper) == OpposedFuel.CAPACITY, "diesel up to the brim: " + diesel(helper));
		helper.succeed();
	}
}
