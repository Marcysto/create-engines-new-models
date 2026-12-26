package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.content.pack.designer.DesignerWear.Kind;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;

import net.createmod.catnip.data.WorldAttached;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A worn engine serviced on the Benchtop Designer: what it says is worn or broken, on both sides, and a Service Kit and new parts setting
 * it right there at the cost they have in the world.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerWearGameTests {

	// The wear mode is a global and the tests of a batch run together: a batch for each setting
	private static final String ON = "designer-wear-on";
	private static final String OFF = "designer-wear-off";
	private static final String SWITCH = "designer-wear-switch";
	private static final BlockPos CORNER = new BlockPos(4, 0, 4);

	@AfterBatch(batch = ON)
	public static void restoreTheMode(ServerLevel level) {
		GameTestConfig.wearMode(false);
	}

	@AfterBatch(batch = SWITCH)
	public static void restoreTheModeAfterSwitch(ServerLevel level) {
		GameTestConfig.wearMode(false);
	}

	private static DesignerToolsGameTests.Bench bench(GameTestHelper helper) {
		DesignerToolsGameTests.Bench bench = new DesignerToolsGameTests.Bench(helper, GameType.SURVIVAL);
		bench.designer.build()
			.load(PackedEngineGameTests.design(helper), CORNER);
		bench.designer.changed();
		return bench;
	}

	private static SchematicLevel level(BenchtopDesignerBlockEntity designer) {
		return designer.build()
			.level();
	}

	private static <T extends BlockEntity> T the(BenchtopDesignerBlockEntity designer, Class<T> type) {
		for (BlockPos at : designer.build()
			.blocks()) {
			BlockEntity entity = level(designer).getBlockEntity(at);
			if (type.isInstance(entity))
				return type.cast(entity);
		}
		throw new AssertionError("No " + type.getSimpleName() + " on the designer");
	}

	private static BlockPos cell(BlockEntity entity) {
		return DesignerGrid.cellOf(entity.getBlockPos());
	}

	private static List<DesignerWear> worn(BenchtopDesignerBlockEntity designer) {
		return DesignerWear.of(level(designer));
	}

	private static boolean near(double one, double other) {
		return Math.abs(one - other) < 1e-6;
	}

	@GameTest(template = "empty_large", batch = ON, timeoutTicks = 200)
	public static void wornPartsAreListedAndServicedAsInTheWorld(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		DesignerToolsGameTests.Bench bench = bench(helper);
		BenchtopDesignerBlockEntity designer = bench.designer;
		helper.assertTrue(worn(designer).isEmpty(), "Nothing is worn on a new engine: " + worn(designer));
		CylinderBlockEntity body = the(designer, CylinderBlockEntity.class);
		BlockPos cell = cell(body);
		body.fitPiston(0.2);
		body.fitRod(0.6);
		the(designer, CylinderHeadBlockEntity.class).addGasketWear(0.05);
		designer.changed();

		List<DesignerWear> both = List.of(new DesignerWear(cell, Kind.ROD, 0.6, false), new DesignerWear(cell, Kind.PISTON, 0.2, true));
		helper.assertTrue(worn(designer).equals(both), "The rod needs a new one, the piston a kit, the gasket nothing yet: " + worn(designer));
		List<DesignerWear> seen = DesignerWear.of(DesignerBuild.view(designer.build()
			.seen(), helper.getLevel()));
		helper.assertTrue(seen.equals(both), "A client reads the same from what it is sent: " + seen);

		bench.hold(CEItems.SERVICE_KIT.asStack());
		helper.runAfterDelay(1, () -> {
			bench.edit(DesignerEditor.Op.USE, cell, 0);
			helper.assertTrue(worn(designer).equals(both.subList(0, 1)), "The kit sets the piston right: " + worn(designer));
			helper.assertTrue(bench.menu.getCarried()
				.getDamageValue() == 1, "for one use of it: " + bench.menu.getCarried()
					.getDamageValue());
			helper.assertTrue(bench.press(DesignerAction.UNDO), "That can be taken back");
			helper.assertTrue(worn(designer).equals(both) && bench.menu.getCarried()
				.getDamageValue() == 0, "with the wear and the use of the kit: " + worn(designer) + ", " + bench.menu.getCarried()
					.getDamageValue());
			helper.assertTrue(bench.press(DesignerAction.REDO) && bench.menu.getCarried()
				.getDamageValue() == 1, "and done again, for the use again");
		});
		helper.runAfterDelay(3, () -> {
			// Used again there is nothing left it can do, and it costs nothing
			bench.edit(DesignerEditor.Op.USE, cell, 0);
			helper.assertTrue(bench.menu.getCarried()
				.getDamageValue() == 1, "A kit that does nothing is not used up");
			bench.hold(ItemStack.EMPTY);
			bench.edit(DesignerEditor.Op.TAKE_PART, cell, 0);
			helper.assertTrue(!bench.standing(cell)
				.getValue(CylinderBlock.HAS_ROD), "The worn rod comes out");
			bench.hold(CEItems.CONNECTING_ROD.asStack());
			bench.edit(DesignerEditor.Op.USE, cell, 0);
			helper.assertTrue(bench.standing(cell)
				.getValue(CylinderBlock.HAS_ROD) && worn(designer).isEmpty(), "and a new one leaves nothing worn: " + worn(designer));
			ItemStack out = designer.stash()
				.getStackInSlot(0);
			helper.assertTrue(CEItems.CONNECTING_ROD.isIn(out) && near(WearService.wearOf(out), 0.6),
				"The old rod is in the stash, as worn as it was: " + out + " " + WearService.wearOf(out));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = ON, timeoutTicks = 200)
	public static void aThrownRodIsNamedClearedAndItsHeadReplaced(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		DesignerToolsGameTests.Bench bench = bench(helper);
		BenchtopDesignerBlockEntity designer = bench.designer;
		CylinderBlockEntity body = the(designer, CylinderBlockEntity.class);
		CylinderHeadBlockEntity head = the(designer, CylinderHeadBlockEntity.class);
		BlockPos cylinder = cell(body), over = cell(head);
		body.throwRod();
		head.breakHead();
		designer.changed();
		List<DesignerWear> failed = worn(designer);
		helper.assertTrue(failed.equals(List.of(new DesignerWear(cylinder, Kind.ROD_THROWN, 1, true),
			new DesignerWear(over, Kind.HEAD_BROKEN, 1, false))), "The wreck wants a kit and the head a new one: " + failed);

		bench.hold(CEItems.SERVICE_KIT.asStack());
		helper.runAfterDelay(1, () -> {
			bench.edit(DesignerEditor.Op.USE, cylinder, 0);
			helper.assertTrue(worn(designer).equals(failed.subList(1, 2)), "The kit clears the wreck: " + worn(designer));
			bench.hold(CEItems.COPPER_GASKET.asStack());
			bench.edit(DesignerEditor.Op.USE, over, 0);
			helper.assertTrue(worn(designer).equals(failed.subList(1, 2)) && bench.menu.getCarried()
				.getCount() == 1, "No gasket mends a broken head, or is spent on one: " + worn(designer));
			bench.hold(ItemStack.EMPTY);
			bench.edit(DesignerEditor.Op.TAKE_BLOCK, over, 0);
			helper.assertTrue(worn(designer).isEmpty(), "With the head off nothing is broken: " + worn(designer));
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", batch = OFF, timeoutTicks = 100)
	public static void withTheModeOffNothingIsSaidOfWear(GameTestHelper helper) {
		GameTestConfig.wearMode(false);
		BenchtopDesignerBlockEntity designer = bench(helper).designer;
		CylinderBlockEntity body = the(designer, CylinderBlockEntity.class);
		body.fitRod(0.9);
		body.throwRod();
		helper.assertTrue(worn(designer).isEmpty(), "Saved wear does not count with the mode off: " + worn(designer));
		helper.succeed();
	}

	/** The figures are of the engine as the mode has it: an open designer takes them again when the mode is switched. */
	@GameTest(template = "empty_large", batch = SWITCH, timeoutTicks = 2400)
	public static void theFiguresAreTakenAgainWhenTheModeIsSwitched(GameTestHelper helper) {
		GameTestConfig.wearMode(false);
		BenchtopDesignerBlockEntity designer = bench(helper).designer;
		the(designer, CylinderBlockEntity.class).throwRod();
		designer.changed();
		boolean[] switched = new boolean[1];
		EveryTick.run(helper, () -> {
			// As an open screen asks
			designer.watch();
			if (!designer.report()
				.measured())
				return;
			if (!switched[0]) {
				helper.assertTrue(designer.report()
					.figures() != null, "With the mode off the saved wreck does not count: " + designer.report());
				switched[0] = true;
				GameTestConfig.wearMode(true);
				designer.watch();
				helper.assertTrue(!designer.report()
					.measured(), "The old figures go at once");
				return;
			}
			helper.assertTrue(designer.report()
				.figures() == null, "With it on, the only cylinder is a wreck: " + designer.report());
			helper.succeed();
		});
	}

	/** The engines' table of levels lets go of one only as a world unloads, which a design's level never does. */
	@GameTest(template = "empty_large", batch = OFF, timeoutTicks = 100)
	public static void aPartFittedOnTheDesignerDoesNotKeepItsLevelInMemory(GameTestHelper helper) throws ReflectiveOperationException {
		DesignerToolsGameTests.Bench bench = bench(helper);
		SchematicLevel design = level(bench.designer);
		BlockPos head = cell(the(bench.designer, CylinderHeadBlockEntity.class));
		bench.hold(CEItems.COPPER_GASKET.asStack());
		bench.edit(DesignerEditor.Op.USE, head, 0);
		helper.assertTrue(bench.menu.getCarried()
			.isEmpty(), "The gasket is fitted");
		EngineTopology.rebuild(design, DesignerGrid.at(head));
		EngineTopology.gearingChanged(design, DesignerGrid.at(head), CEBlocks.CRANKSHAFT.getDefaultState());

		Field table = EngineTopology.class.getDeclaredField("TOPOLOGIES");
		table.setAccessible(true);
		Field levels = WorldAttached.class.getDeclaredField("attached");
		levels.setAccessible(true);
		Map<?, ?> kept = (Map<?, ?>) levels.get(table.get(null));
		helper.assertTrue(kept.containsKey(helper.getLevel()), "The world's own level is in the table");
		helper.assertTrue(!kept.containsKey(design), "The design's is not");
		helper.succeed();
	}
}
