package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngineSmall;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.crankshaft.CrankThrowBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerDials;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.DesignerPlacing;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerTurns;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The benchtop designer's working tools, asked for as its screen asks: undo and redo that make and lose nothing, more of a block into
 * the hand, a block's dials, a block turned before it is put down, and the wrench and the Timing Tool on a build.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerToolsGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);
	private static final BlockPos CELL = new BlockPos(2, 0, 2);
	private static final int MENU = 7;

	/** A player with the designer open, who asks as their screen would. */
	static final class Bench {

		final GameTestHelper helper;
		final BenchtopDesignerBlockEntity designer;
		final Player player;
		final BenchtopDesignerMenu menu;

		Bench(GameTestHelper helper, GameType mode) {
			this.helper = helper;
			helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
			designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
			player = helper.makeMockPlayer(mode);
			player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER.north(2))));
			menu = BenchtopDesignerMenu.server(MENU, player.getInventory(), designer);
			player.containerMenu = menu;
		}

		void hold(ItemStack stack) {
			menu.setCarried(stack);
		}

		/** On the block or into the empty cell at {@code cell}. */
		boolean edit(DesignerEditor.Op op, BlockPos cell, int turns) {
			return DesignerAction.edit(MENU, op, aim(cell), turns)
				.apply(player);
		}

		boolean press(int kind) {
			return DesignerAction.button(MENU, kind, 0)
				.apply(player);
		}

		BlockState standing(BlockPos cell) {
			return designer.build()
				.level()
				.getBlockState(DesignerGrid.at(cell));
		}

		int blocks() {
			return designer.build()
				.blocks()
				.size();
		}

		/** Every item the player and the stash hold. */
		int items() {
			int total = menu.getCarried()
				.getCount();
			for (int slot = 0; slot < player.getInventory()
				.getContainerSize(); slot++)
				total += player.getInventory()
					.getItem(slot)
					.getCount();
			for (int slot = 0; slot < designer.stash()
				.getSlots(); slot++)
				total += designer.stash()
					.getStackInSlot(slot)
					.getCount();
			return total;
		}
	}

	private static DesignerEditor.Aim aim(BlockPos cell) {
		return new DesignerEditor.Aim(cell, Direction.UP, new Vec3(0.5, 0.5, 0.5), 0, 45);
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void undoAndRedoMakeAndLoseNothing(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		bench.hold(CEBlocks.CYLINDER.asStack(3));
		helper.assertTrue(!bench.press(DesignerAction.UNDO), "With nothing done, there is nothing to undo");
		bench.edit(DesignerEditor.Op.USE, CELL, 0);
		bench.hold(WearService.withWear(CEItems.PISTON.asStack(), 0.4));
		bench.player.getInventory()
			.setItem(0, CEBlocks.CYLINDER.asStack(2));
		helper.runAfterDelay(1, () -> {
			bench.edit(DesignerEditor.Op.USE, CELL, 0);
			helper.assertTrue(bench.items() == 2 && bench.menu.getCarried()
				.isEmpty(), "The piston is in the cylinder: " + bench.items());
			helper.assertTrue(bench.press(DesignerAction.UNDO), "The piston comes out");
			helper.assertTrue(Math.abs(WearService.wearOf(bench.menu.getCarried()) - 0.4) < 1e-6,
				"into the hand, as worn as it was: " + bench.menu.getCarried());
			helper.assertTrue(bench.press(DesignerAction.UNDO) && bench.blocks() == 0, "and then the cylinder");
			helper.runAfterDelay(1, () -> {
				helper.assertTrue(bench.items() == 4, "Three cylinders and a piston, as at the start: " + bench.items());
				helper.assertTrue(!bench.press(DesignerAction.UNDO), "Then there is no more to undo");
				helper.assertTrue(bench.press(DesignerAction.REDO) && bench.press(DesignerAction.REDO), "Both can be done again");
				helper.assertTrue(bench.blocks() == 1 && bench.items() == 2, "and are paid for again: " + bench.items());
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void whatIsNoLongerThereToGiveBackCannotBeUndone(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		bench.hold(CEBlocks.CYLINDER.asStack(1));
		bench.edit(DesignerEditor.Op.USE, CELL, 0);
		bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL, 0);
		helper.assertTrue(bench.blocks() == 0 && bench.items() == 1, "The cylinder is in the stash");
		// Spent elsewhere: undoing the taking out must not put a second one on the designer
		bench.designer.stash()
			.setStackInSlot(0, ItemStack.EMPTY);
		helper.assertTrue(!bench.press(DesignerAction.UNDO) && bench.blocks() == 0, "With the cylinder gone it cannot go back");
		bench.designer.stash()
			.setStackInSlot(4, CEBlocks.CYLINDER.asStack(1));
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(bench.press(DesignerAction.UNDO) && bench.blocks() == 1 && bench.items() == 0,
				"With one to give, it does, and that one is taken: " + bench.items());

			// A full inventory drops things on the floor, where no count finds them
			bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL, 0);
			helper.runAfterDelay(1, () -> {
				bench.press(DesignerAction.UNDO);
				for (int slot = 0; slot < bench.designer.stash()
					.getSlots(); slot++)
					bench.designer.stash()
						.setStackInSlot(slot, new ItemStack(Items.DIRT, 64));
				for (int slot = 0; slot < bench.player.getInventory()
					.getContainerSize(); slot++)
					bench.player.getInventory()
						.setItem(slot, new ItemStack(Items.DIRT, 64));
				bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL, 0);
				helper.assertTrue(bench.blocks() == 0 && !bench.press(DesignerAction.UNDO) && bench.blocks() == 0,
					"What fell to the floor is not undone");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aCreativeStepIsNotASurvivalPlayersToTakeBack(GameTestHelper helper) {
		Bench free = new Bench(helper, GameType.CREATIVE);
		free.hold(CEBlocks.CYLINDER.asStack(1));
		free.edit(DesignerEditor.Op.USE, CELL, 0);
		free.edit(DesignerEditor.Op.TAKE_BLOCK, CELL, 0);
		Player other = helper.makeMockPlayer(GameType.SURVIVAL);
		other.setPos(free.player.position());
		other.containerMenu = BenchtopDesignerMenu.server(MENU, other.getInventory(), free.designer);
		helper.assertTrue(!DesignerAction.button(MENU, DesignerAction.UNDO, 0)
			.apply(other) && free.blocks() == 0, "A block taken off for nothing is not handed to a survival player");
		helper.assertTrue(free.press(DesignerAction.UNDO) && free.blocks() == 1, "The creative player may have it back");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void loadingAndClearingAWholeEngineCanBeUndone(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngineSmall(helper);
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		ItemStack sheet = new ItemStack(CEItems.BLUEPRINT.get());
		sheet.set(CEComponents.BLUEPRINT.get(), recorded);
		BenchtopDesignerGameTests.giveWhatItCosts(bench.player, recorded);
		bench.hold(sheet);
		int had = bench.items();
		helper.assertTrue(bench.press(DesignerAction.LOAD) && bench.blocks() == recorded.parts(), "It loads");
		helper.assertTrue(bench.press(DesignerAction.UNDO) && bench.blocks() == 0 && bench.items() == had,
			"Undone, every part is back: " + bench.items() + " of " + had);
		helper.assertTrue(bench.press(DesignerAction.REDO) && bench.items() == 1, "Done again, every part is paid: " + bench.items());
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(bench.press(DesignerAction.CLEAR) && bench.blocks() == 0 && bench.items() == had, "Cleared, all is back");
			helper.assertTrue(bench.press(DesignerAction.UNDO) && bench.blocks() == recorded.parts() && bench.items() == 1,
				"and undone, all of it stands again: " + bench.items());
			helper.assertTrue(bench.designer.report()
				.packs(), "a working engine as before: " + bench.designer.report());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void theMiddleButtonFetchesMoreOfABlock(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.SURVIVAL);
		bench.hold(CEBlocks.CYLINDER.asStack(1));
		bench.edit(DesignerEditor.Op.USE, CELL, 0);
		helper.assertTrue(!DesignerAction.pick(MENU, CELL)
			.apply(bench.player) && bench.items() == 0, "A player with none gets none");
		bench.player.getInventory()
			.setItem(12, CEBlocks.CYLINDER.asStack(5));
		bench.hold(CEItems.PISTON.asStack(2));
		helper.assertTrue(DesignerAction.pick(MENU, CELL)
			.apply(bench.player), "One with some takes them up");
		helper.assertTrue(bench.menu.getCarried()
			.is(CEBlocks.CYLINDER.asItem()) && bench.items() == 7 && bench.player.getInventory()
				.getItem(12)
				.is(CEItems.PISTON.get()), "and what they held goes where those were: " + bench.menu.getCarried());
		helper.assertTrue(!DesignerAction.pick(MENU, new BlockPos(-1, 0, 400))
			.apply(bench.player), "Nothing is fetched from outside the grid");
		Bench free = new Bench(helper, GameType.CREATIVE);
		free.hold(CEBlocks.CYLINDER.asStack(1));
		free.edit(DesignerEditor.Op.USE, CELL, 0);
		free.hold(ItemStack.EMPTY);
		DesignerAction.pick(MENU, CELL)
			.apply(free.player);
		helper.assertTrue(free.menu.getCarried()
			.getCount() == 64, "A creative player is given a stack: " + free.menu.getCarried());
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBlocksDialsAreSetOnTheDesigner(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		bench.hold(CEBlocks.CRANK_THROW.asStack(1));
		helper.assertTrue(bench.edit(DesignerEditor.Op.USE, CELL, 0), "A throw stands");
		var dials = DesignerDials.on(bench.designer.build()
			.level(), DesignerGrid.at(CELL));
		helper.assertTrue(dials.size() == 1 && dials.get(0)
			.dial()
			.name()
			.equals("throw_angle"), "with its angle to set: " + dials.size());
		helper.assertTrue(DesignerAction.dial(MENU, CELL, 0, -1)
			.apply(bench.player), "Turned back from nothing");
		helper.assertTrue(angle(bench) == 345, "it goes round: " + angle(bench));
		helper.assertTrue(!DesignerAction.dial(MENU, CELL, 3, 1)
			.apply(bench.player) && !DesignerAction.dial(MENU, CELL, 0, Integer.MIN_VALUE)
				.apply(bench.player), "A dial that is not there, or a wild number, is not obeyed");
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(angle(bench) == 345, "and changes nothing: " + angle(bench));
			bench.press(DesignerAction.UNDO);
			helper.assertTrue(angle(bench) == 0, "A dial is undone like anything else: " + angle(bench));
			var level = bench.designer.build()
				.level();
			BlockPos at = DesignerGrid.at(CELL);
			level.setBlock(at, level.getBlockState(at)
				.setValue(CrankThrowBlock.SPLIT_PIN, true), 3);
			helper.assertTrue(DesignerDials.on(level, at)
				.size() == 2, "A split pin brings the angle between its two pins");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void theFiringGapsAreNamedOnceEach(GameTestHelper helper) {
		DesignerReport none = DesignerReport.EMPTY.withFirings(new float[0]);
		DesignerReport even = DesignerReport.EMPTY.withFirings(new float[] {180.2f, 179.9f, 180, 179.9f});
		DesignerReport uneven = DesignerReport.EMPTY.withFirings(new float[] {270, 90, 270, 90});
		helper.assertTrue(none.gaps()
			.isEmpty(), "A single cylinder has no gaps: " + none.gaps());
		helper.assertTrue(even.gaps()
			.equals(List.of(180)), "Even firing is one gap: " + even.gaps());
		helper.assertTrue(uneven.gaps()
			.equals(List.of(90, 270)), "Uneven firing names each: " + uneven.gaps());
		DesignerReport wild = DesignerReport.EMPTY.withFirings(new float[] {10, 20, 30, 40, 50, 60, 70, 80, 360});
		helper.assertTrue(wild.gaps()
			.size() == 6, "No more than fit the pane: " + wild.gaps());
		helper.assertTrue(DesignerReport.load(uneven.save())
			.equals(uneven), "A client reads the same report: " + DesignerReport.load(uneven.save()));
		helper.succeed();
	}

	/** Another block in a cell brings its own block entity, whatever stood there before; the build used to keep the first one's. */
	@GameTest(template = "empty_large")
	public static void aBlockPutWhereAnotherStoodIsItself(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		bench.hold(CEBlocks.CRANK_THROW.asStack(1));
		helper.assertTrue(bench.edit(DesignerEditor.Op.USE, CELL, 0), "A throw stands");
		bench.hold(ItemStack.EMPTY);
		helper.assertTrue(bench.edit(DesignerEditor.Op.TAKE_BLOCK, CELL, 0), "and is taken off");
		var level = bench.designer.build()
			.level();
		helper.assertTrue(level.getBlockEntity(DesignerGrid.at(CELL)) == null, "with its block entity: " + level.getBlockEntity(DesignerGrid.at(CELL)));
		bench.hold(CEBlocks.CYLINDER_HEAD.asStack(1));
		helper.assertTrue(bench.edit(DesignerEditor.Op.USE, CELL, 0), "A head stands there");
		helper.assertTrue(level.getBlockEntity(DesignerGrid.at(CELL)) instanceof CylinderHeadBlockEntity, "and is one: "
			+ level.getBlockEntity(DesignerGrid.at(CELL)));
		helper.succeed();
	}

	private static double angle(Bench bench) {
		return ((CrankshaftBlockEntity) bench.designer.build()
			.level()
			.getBlockEntity(DesignerGrid.at(CELL))).throwAngle();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBlockStandsAsItWasShownAndTurned(GameTestHelper helper) {
		Bench bench = new Bench(helper, GameType.CREATIVE);
		BlockPos high = new BlockPos(5, 6, 5);
		for (int turns = 0; turns < 4; turns++) {
			BlockPos cell = high.east(turns * 2);
			ItemStack shaft = AllBlocks.SHAFT.asStack();
			DesignerPlacing shown = DesignerPlacing.of(bench.designer.build()
				.level(), bench.player, shaft, aim(cell), turns);
			helper.assertTrue(shown != null && shown.fits() && shown.cell()
				.equals(cell), "A block may stand on nothing, in the cell pointed at: " + shown);
			bench.hold(shaft);
			// Straight through the editor: the screen's ask is held to a few a tick
			DesignerEditor.apply(bench.player, helper.getLevel(), bench.designer.getBlockPos(), bench.designer.build(), DesignerEditor.Op.USE,
				aim(cell), turns, hand(bench), drop -> {
				});
			helper.assertTrue(bench.standing(cell)
				.equals(shown.state()), "It stands as shown: " + bench.standing(cell) + ", " + shown.state());
		}
		BlockState first = bench.standing(high), second = bench.standing(high.east(2)), fourth = bench.standing(high.east(6));
		helper.assertTrue(first != second && first == fourth && DesignerTurns.ways(first) == 3, "Three ways to turn a shaft, then round again");
		helper.assertTrue(DesignerPlacing.of(bench.designer.build()
			.level(), bench.player, AllBlocks.SHAFT.asStack(), aim(new BlockPos(0, DesignerGrid.HEIGHT, 0)), 0) == null, "None above the grid");
		helper.succeed();
	}

	private static DesignerEditor.Hand hand(Bench bench) {
		return new DesignerEditor.Hand() {
			@Override
			public ItemStack get() {
				return bench.menu.getCarried();
			}

			@Override
			public void set(ItemStack stack) {
				bench.menu.setCarried(stack);
			}
		};
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void theWrenchAndTheTimingToolWorkOnABuild(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = BlueprintRigs.recordedTestEngine(helper);
		Bench bench = new Bench(helper, GameType.CREATIVE);
		bench.hold(AllBlocks.SHAFT.asStack());
		bench.edit(DesignerEditor.Op.USE, CELL, 0);
		BlockState before = bench.standing(CELL);
		bench.hold(AllItems.WRENCH.asStack());
		DesignerEditor.Aim side = new DesignerEditor.Aim(CELL, before.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS) == Direction.Axis.Y
			? Direction.NORTH : Direction.UP, new Vec3(0.5, 0.5, 0.5), 0, 45);
		helper.assertTrue(DesignerAction.edit(MENU, DesignerEditor.Op.USE, side)
			.apply(bench.player) && !bench.standing(CELL)
				.equals(before), "The wrench turns the shaft: " + bench.standing(CELL));
		bench.press(DesignerAction.CLEAR);
		helper.runAfterDelay(1, () -> {
			ItemStack sheet = new ItemStack(CEItems.BLUEPRINT.get());
			sheet.set(CEComponents.BLUEPRINT.get(), recorded);
			bench.hold(sheet);
			helper.assertTrue(bench.press(DesignerAction.LOAD), "The badly timed engine loads");
			List<BlockPos> lobes = lobes(bench);
			helper.assertTrue(lobes.size() == 1, "It has a cam lobe: " + lobes.size());
			double timed = lobe(bench, lobes.get(0));
			bench.hold(CEItems.TIMING_TOOL.asStack());
			BlockPos cell = DesignerGrid.cellOf(lobes.get(0));
			bench.edit(DesignerEditor.Op.USE, cell, 0);
			helper.assertTrue(lobe(bench, lobes.get(0)) != timed, "The Timing Tool times it: " + timed);
			helper.succeed();
		});
	}

	private static List<BlockPos> lobes(Bench bench) {
		return bench.designer.build()
			.blocks()
			.stream()
			.filter(at -> bench.designer.build()
				.level()
				.getBlockState(at)
				.is(CEBlocks.CAM_LOBE.get()))
			.toList();
	}

	private static double lobe(Bench bench, BlockPos at) {
		return ((com.createengines.content.camshaft.CamshaftBlockEntity) bench.designer.build()
			.level()
			.getBlockEntity(at)).lobeAngle();
	}
}
