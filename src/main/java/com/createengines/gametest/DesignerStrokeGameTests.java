package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A row drawn on the benchtop designer: one ask from the screen, paid for block by block and taken back as one step. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerStrokeGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);
	private static final BlockPos CELL = new BlockPos(2, 0, 2);
	private static final int MENU = 9;

	/** A survival player with the designer open. */
	private static final class Bench {

		final BenchtopDesignerBlockEntity designer;
		final Player player;
		final BenchtopDesignerMenu menu;

		Bench(GameTestHelper helper) {
			helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
			designer = (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
			player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER.north(2))));
			menu = BenchtopDesignerMenu.server(MENU, player.getInventory(), designer);
			player.containerMenu = menu;
		}

		void hold(ItemStack stack) {
			menu.setCarried(stack);
		}

		int held() {
			return menu.getCarried()
				.getCount();
		}

		boolean row(BlockPos from, BlockPos to) {
			return DesignerAction.row(MENU, aim(from), to, 0)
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
	}

	private static DesignerEditor.Aim aim(BlockPos cell) {
		return new DesignerEditor.Aim(cell, Direction.UP, new Vec3(0.5, 0.5, 0.5), 0, 45);
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aRowIsPaidForBlockByBlockAndTakenBackAtOnce(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.hold(AllBlocks.ANDESITE_CASING.asStack(8));
		helper.assertTrue(bench.row(CELL, CELL.east(4)), "A row is drawn");
		helper.assertTrue(bench.blocks() == 5 && bench.held() == 3, "Five stand: " + bench.blocks() + ", held " + bench.held());
		helper.assertTrue(bench.press(DesignerAction.UNDO), "One step takes it back");
		helper.assertTrue(bench.blocks() == 0 && bench.held() == 8, "All of it: " + bench.blocks() + ", held " + bench.held());
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aRowStopsWhenTheHandRunsOutAndAColumnRisesFromTheFloor(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.hold(AllBlocks.ANDESITE_CASING.asStack(3));
		bench.row(CELL, CELL.above(5));
		helper.assertTrue(bench.blocks() == 3 && bench.held() == 0, "Three is all there were: " + bench.blocks());
		helper.assertTrue(!bench.standing(CELL.above(2))
			.isAir(), "One on another");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aRowOnTopOfAShorterOneCarriesOnAtItsHeight(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.hold(AllBlocks.ANDESITE_CASING.asStack(16));
		bench.row(CELL, CELL.east(2));
		bench.row(CELL, CELL.east(4));
		helper.assertTrue(bench.blocks() == 8, "Three below and five above: " + bench.blocks());
		for (int along = 0; along <= 4; along++)
			helper.assertTrue(!bench.standing(CELL.above()
				.east(along))
				.isAir(), "The upper row reaches " + along);
		helper.assertTrue(bench.standing(CELL.east(3))
			.isAir(), "and nothing is put under its end");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aPartDrawnAlongIsFittedToWhatStandsAndNothingElse(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.hold(CEBlocks.CYLINDER.asStack(2));
		bench.row(CELL, CELL.east());
		bench.hold(CEItems.PISTON.asStack(4));
		helper.assertTrue(bench.row(CELL, CELL.east(3)), "Pistons are drawn along the cylinders");
		helper.assertTrue(bench.standing(CELL)
			.getValue(CylinderBlock.HAS_PISTON) && bench.standing(CELL.east())
				.getValue(CylinderBlock.HAS_PISTON),
			"Each cylinder has one");
		helper.assertTrue(bench.blocks() == 2 && bench.held() == 2, "Two used and no more: " + bench.held());
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void everyBlockOfARowStandsAsItsFirstDoesHoweverItWasTurned(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.hold(CEBlocks.CAM_LOBE.asStack(16));
		// Three ways to turn a shaft, each row clear of the last
		for (int turns = 0; turns < 3; turns++) {
			BlockPos from = CELL.south(turns * 2);
			helper.assertTrue(DesignerAction.row(MENU, aim(from), from.east(3), turns)
				.apply(bench.player), "A row is drawn, turned " + turns);
			BlockState first = bench.standing(from);
			for (int along = 1; along <= 3; along++)
				helper.assertTrue(bench.standing(from.east(along))
					.equals(first), "Turned " + turns + ", " + along + " along stands " + bench.standing(from.east(along)) + ", not " + first);
		}
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aCrookedRowOrOneOffTheDesignerIsNotObeyed(GameTestHelper helper) {
		Bench bench = new Bench(helper);
		bench.hold(AllBlocks.ANDESITE_CASING.asStack(8));
		helper.assertTrue(!bench.row(CELL, CELL.east(2)
			.south(2)), "A row is straight");
		helper.assertTrue(!bench.row(CELL, CELL.east(40)), "and ends on the designer");
		helper.assertTrue(bench.blocks() == 0 && bench.held() == 8, "Neither laid anything");
		helper.succeed();
	}
}
