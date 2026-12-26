package com.createengines.gametest;

import static com.createengines.gametest.BlueprintRigs.recordedTestEngine;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.WearService;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerCommands;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 2 (docs/ROADMAP-3.0.md): the designer's editor, on the server. Blocks placed, parts fitted and taken
 * out move items exactly as in the world; a blueprint and a packed engine load onto the designer and pack again; a broken designer
 * hands everything back; and an ask from the screen is obeyed only for a player who has the designer open.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerEditorGameTests {

	private static final BlockPos DESIGNER = new BlockPos(14, 2, 2);
	private static final BlockPos CELL = new BlockPos(2, 0, 2);

	/** A blueprint with {@code recorded} in it. */
	private static ItemStack blueprint(RecordedBlueprint recorded) {
		ItemStack stack = new ItemStack(CEItems.BLUEPRINT.get());
		stack.set(CEComponents.BLUEPRINT.get(), recorded);
		return stack;
	}

	private static RecordedBlueprint recordedOn(ItemStack stack) {
		return stack.get(CEComponents.BLUEPRINT.get());
	}

	private static final class Held implements DesignerEditor.Hand {
		ItemStack stack = ItemStack.EMPTY;

		@Override
		public ItemStack get() {
			return stack;
		}

		@Override
		public void set(ItemStack next) {
			stack = next;
		}
	}

	static BenchtopDesignerBlockEntity designer(GameTestHelper helper) {
		helper.setBlock(DESIGNER, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState());
		return (BenchtopDesignerBlockEntity) helper.getBlockEntity(DESIGNER);
	}

	private static Player player(GameTestHelper helper, GameType mode) {
		Player player = helper.makeMockPlayer(mode);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER.north(2))));
		return player;
	}

	private static boolean edit(GameTestHelper helper, Player player, BenchtopDesignerBlockEntity designer, DesignerEditor.Op op, BlockPos cell,
		Direction face, Held held) {
		boolean changed = DesignerEditor.apply(player, helper.getLevel(), designer.getBlockPos(), designer.build(), op,
			new DesignerEditor.Aim(cell, face, new Vec3(0.5, face == Direction.UP ? 1 : 0.5, 0.5), 0, 45), held,
			drop -> player.getInventory()
				.add(drop));
		if (changed)
			designer.changed();
		return changed;
	}

	private static BlockState standing(BenchtopDesignerBlockEntity designer, BlockPos cell) {
		return designer.build()
			.level()
			.getBlockState(DesignerGrid.at(cell));
	}

	private static int count(Player player, ItemStack like) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (ItemStack.isSameItem(player.getInventory()
				.getItem(slot), like))
				total += player.getInventory()
					.getItem(slot)
					.getCount();
		return total;
	}

	private static int everything(Player player) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			total += player.getInventory()
				.getItem(slot)
				.getCount();
		return total;
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBlockAndItsPartsArePaidForAndHandedBackWithTheirWear(GameTestHelper helper) {
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.SURVIVAL);
		Held held = new Held();
		ItemStack cylinder = CEBlocks.CYLINDER.asStack();

		held.stack = CEBlocks.CYLINDER.asStack(2);
		helper.assertTrue(edit(helper, player, designer, DesignerEditor.Op.USE, CELL, Direction.UP, held), "A cylinder goes on the floor");
		helper.assertTrue(standing(designer, CELL).is(CEBlocks.CYLINDER.get()), "It stands in the cell: " + standing(designer, CELL));
		helper.assertTrue(held.stack.getCount() == 1, "One cylinder was paid: " + held.stack);

		ItemStack worn = WearService.withWear(CEItems.PISTON.asStack(), 0.4);
		held.stack = worn.copy();
		edit(helper, player, designer, DesignerEditor.Op.USE, CELL, Direction.UP, held);
		helper.assertTrue(standing(designer, CELL).getValue(CylinderBlock.HAS_PISTON), "The piston is fitted");
		helper.assertTrue(held.stack.isEmpty(), "The piston left the hand: " + held.stack);

		edit(helper, player, designer, DesignerEditor.Op.TAKE_PART, CELL, Direction.UP, held);
		helper.assertTrue(!standing(designer, CELL).getValue(CylinderBlock.HAS_PISTON), "The piston is out again");
		ItemStack back = ItemStack.EMPTY;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(CEItems.PISTON.get()))
				back = player.getInventory()
					.getItem(slot);
		helper.assertTrue(back.getCount() == 1 && Math.abs(WearService.wearOf(back) - 0.4) < 1e-6,
			"It comes back with the wear it had, mended by nothing: " + back + " " + WearService.wearOf(back));

		edit(helper, player, designer, DesignerEditor.Op.TAKE_BLOCK, CELL, Direction.UP, held);
		helper.assertTrue(designer.build()
			.isEmpty(), "The designer is empty again");
		helper.assertTrue(count(player, cylinder) == 1 && everything(player) == 2,
			"The cylinder and the piston came back, and nothing else: " + everything(player));
		helper.succeed();
	}

	/** Whether the pipe standing in {@code cell} is open on its {@code side}. */
	private static boolean open(BenchtopDesignerBlockEntity designer, BlockPos cell, Direction side) {
		return standing(designer, cell).getValue(ManifoldBlock.CONNECTIONS.get(side));
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aPipeAlreadyStandingJoinsWhatIsSetAgainstIt(GameTestHelper helper) {
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.CREATIVE);
		Held held = new Held();
		BlockPos intake = CELL, exhaust = CELL.south(3);

		held.stack = CEBlocks.INTAKE_MANIFOLD.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, intake, Direction.UP, held);
		held.stack = CEBlocks.AIR_INTAKE.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, intake, Direction.UP, held);
		helper.assertTrue(standing(designer, intake.above()).is(CEBlocks.AIR_INTAKE.get()), "The intake stands on the pipe");
		helper.assertTrue(open(designer, intake, Direction.UP), "and the pipe opens to it: " + standing(designer, intake));

		held.stack = CEBlocks.EXHAUST_MANIFOLD.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, exhaust, Direction.UP, held);
		held.stack = CEBlocks.EXHAUST_OUTLET.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, exhaust, Direction.UP, held);
		helper.assertTrue(open(designer, exhaust, Direction.UP), "So does the exhaust's: " + standing(designer, exhaust));

		held.stack = CEBlocks.CYLINDER_HEAD.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, intake.west(), Direction.UP, held);
		helper.assertTrue(open(designer, intake, Direction.WEST), "A head set beside a pipe: " + standing(designer, intake));

		held.stack = CEBlocks.INTAKE_MANIFOLD.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, intake.north(), Direction.UP, held);
		helper.assertTrue(open(designer, intake, Direction.NORTH) && open(designer, intake.north(), Direction.SOUTH),
			"Two pipes join both ways: " + standing(designer, intake));
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aPipeJoinsAnIntakeTurnedOntoIt(GameTestHelper helper) {
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.CREATIVE);
		Held held = new Held();
		BlockPos beside = CELL.east();

		held.stack = CEBlocks.INTAKE_MANIFOLD.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, CELL, Direction.UP, held);
		held.stack = CEBlocks.AIR_INTAKE.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, beside, Direction.UP, held);
		helper.assertTrue(!open(designer, CELL, Direction.EAST), "Its mouth up, the intake has no back to the pipe");
		for (int turn = 0; turn < 4 && standing(designer, beside).getValue(PortOpeningBlock.FACING) != Direction.EAST; turn++)
			edit(helper, player, designer, DesignerEditor.Op.TURN, beside, Direction.SOUTH, held);
		helper.assertTrue(standing(designer, beside).getValue(PortOpeningBlock.FACING) == Direction.EAST,
			"Turned to face away: " + standing(designer, beside));
		helper.assertTrue(open(designer, CELL, Direction.EAST), "and the pipe opens to it: " + standing(designer, CELL));
		helper.succeed();
	}

	private static FluidTankBlockEntity tank(BenchtopDesignerBlockEntity designer, BlockPos cell) {
		return (FluidTankBlockEntity) designer.build()
			.level()
			.getBlockEntity(DesignerGrid.at(cell));
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void tanksJoinOnTheDesignerAndKeepTheirFluidApartAgain(GameTestHelper helper) {
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.CREATIVE);
		Held held = new Held();
		held.stack = AllBlocks.FLUID_TANK.asStack();
		edit(helper, player, designer, DesignerEditor.Op.USE, CELL, Direction.UP, held);
		tank(designer, CELL).getTankInventory()
			.fill(new FluidStack(Fluids.WATER, 3000), FluidAction.EXECUTE);
		edit(helper, player, designer, DesignerEditor.Op.USE, CELL, Direction.UP, held);
		FluidTankBlockEntity upper = tank(designer, CELL.above());
		helper.assertTrue(upper.getController()
			.equals(tank(designer, CELL).getBlockPos()) && tank(designer, CELL).getHeight() == 2,
			"A tank set on a tank is one tank with it: " + upper.getController());

		edit(helper, player, designer, DesignerEditor.Op.TAKE_BLOCK, CELL, Direction.UP, held);
		upper = tank(designer, CELL.above());
		helper.assertTrue(upper.isController() && upper.getHeight() == 1, "The one left stands alone: " + upper.getController());
		helper.assertTrue(upper.getTankInventory()
			.getFluidAmount() == 3000, "and has the fluid: " + upper.getTankInventory()
				.getFluidAmount());
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aBlueprintLoadsForEveryPartAndTakingItApartGivesThemAll(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.SURVIVAL);
		Held held = new Held();
		held.stack = blueprint(recorded);

		helper.assertTrue(!DesignerCommands.load(player, designer, held) && designer.build()
			.isEmpty(), "With no parts, nothing is loaded");

		BenchtopDesignerGameTests.giveWhatItCosts(player, recorded);
		int paid = everything(player);
		helper.assertTrue(DesignerCommands.load(player, designer, held), "With every part it loads");
		helper.assertTrue(everything(player) == 0, "Every part is taken: " + everything(player) + " left");
		helper.assertTrue(designer.build()
			.blocks()
			.size() == recorded.parts(), "Every part stands: " + designer.build()
				.blocks()
				.size() + " of " + recorded.parts());
		helper.assertTrue(designer.report()
			.packs() && designer.report()
				.cylinders() > 0, "The designer finds one engine in it: " + designer.report());

		DesignerCommands.clear(player, helper.getLevel(), designer, drop -> player.getInventory()
			.add(drop));
		helper.assertTrue(designer.build()
			.isEmpty(), "Cleared, nothing stands");
		helper.assertTrue(everything(player) == paid, "Every part comes back: " + everything(player) + " of " + paid);
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void whatIsBuiltPacksAndAPackGoesBackOnTheDesigner(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.CREATIVE);
		Held held = new Held();
		held.stack = blueprint(recorded);
		DesignerCommands.load(player, designer, held);

		Held blank = new Held();
		blank.stack = new ItemStack(CEItems.BLUEPRINT.get());
		helper.assertTrue(DesignerCommands.record(player, designer, blank) && recordedOn(blank.stack)
			.parts() == recorded.parts(), "The designer records what stands on it: " + blank.stack);

		helper.assertTrue(DesignerCommands.pack(player, designer), "What stands packs");
		helper.assertTrue(designer.build()
			.isEmpty() && designer.report()
				.empty(), "Packing empties the designer");
		ItemStack pack = ItemStack.EMPTY;
		for (int slot = 0; slot < player.getInventory()
			.getContainerSize(); slot++)
			if (player.getInventory()
				.getItem(slot)
				.is(CEPackBlocks.PACKED_ENGINE.asItem()))
				pack = player.getInventory()
					.getItem(slot);
		helper.assertTrue(!pack.isEmpty(), "The player is handed a Packed Engine");

		Player survival = player(helper, GameType.SURVIVAL);
		held.stack = pack.copy();
		helper.assertTrue(DesignerCommands.load(survival, designer, held), "A Packed Engine loads back onto the designer");
		helper.assertTrue(held.stack.isEmpty(), "and is used up doing so: " + held.stack);
		helper.assertTrue(designer.build()
			.blocks()
			.size() == recorded.parts(), "with all its blocks");
		helper.assertTrue(!DesignerCommands.load(survival, designer, held), "A designer that holds a build takes no other");
		helper.succeed();
	}

	/** The recorded engine loaded onto the designer, with fuel poured into its head. */
	static void loadFuelled(GameTestHelper helper, BenchtopDesignerBlockEntity designer, RecordedBlueprint recorded) {
		Held held = new Held();
		held.stack = blueprint(recorded);
		DesignerCommands.load(player(helper, GameType.CREATIVE), designer, held);
		helper.assertTrue(!designer.report()
			.fuelled(), "A blueprint brings no fuel");
		for (BlockPos at : designer.build()
			.blocks())
			if (designer.build()
				.level()
				.getBlockEntity(at) instanceof CylinderHeadBlockEntity head)
				head.tank()
					.fill(new FluidStack(CEFluids.DIESEL.get()
						.getSource(), 250), FluidAction.EXECUTE);
		designer.changed();
		helper.assertTrue(designer.report()
			.fuelled(), "Fuel poured into a head is seen");
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aFuelledBuildIsRatedAtTheDesignersSize(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = BlueprintRigs.recordedTestEngineSmall(helper);
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, recorded);
		EveryTick.run(helper, designer::watch);
		helper.succeedWhen(() -> helper.assertTrue(designer.report()
			.figures() != null && designer.report()
				.figures()
				.peakTorque() > 0 && designer.report()
					.fuel() > 0, "The build is rated, its fuel too: " + designer.report()));
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aBuildThatMakesNoPowerIsSaidToNotLeftMeasuring(GameTestHelper helper) throws BlueprintException {
		// The tuned recording: its throw angle was moved without retiming it, so it makes no torque
		RecordedBlueprint recorded = recordedTestEngine(helper);
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, recorded);
		EveryTick.run(helper, designer::watch);
		helper.succeedWhen(() -> helper.assertTrue(designer.report()
			.measured() && designer.report()
				.figures() == null, "The build is found to make nothing: " + designer.report()));
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void theDesignerObeysOnlyAPlayerWhoHasItOpenAndOnlyInsideItsGrid(GameTestHelper helper) {
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = player(helper, GameType.CREATIVE);
		DesignerEditor.Aim floor = new DesignerEditor.Aim(CELL, Direction.UP, new Vec3(0.5, 0, 0.5), 0, 45);
		ItemStack cylinder = CEBlocks.CYLINDER.asStack(1);

		helper.assertTrue(!DesignerAction.edit(7, DesignerEditor.Op.USE, floor)
			.apply(player), "A player with no designer open is not obeyed");
		BenchtopDesignerMenu menu = BenchtopDesignerMenu.server(7, player.getInventory(), designer);
		player.containerMenu = menu;
		menu.setCarried(cylinder.copy());
		helper.assertTrue(!DesignerAction.edit(8, DesignerEditor.Op.USE, floor)
			.apply(player), "Nor for another screen's id");
		for (BlockPos outside : List.of(new BlockPos(-1, 0, 0), new BlockPos(DesignerGrid.WIDTH, 0, 0), new BlockPos(0, DesignerGrid.HEIGHT, 0)))
			helper.assertTrue(!DesignerAction.edit(7, DesignerEditor.Op.USE, new DesignerEditor.Aim(outside, Direction.UP, Vec3.ZERO, 0, 0))
				.apply(player), "Nor outside the grid: " + outside);
		helper.assertTrue(designer.build()
			.isEmpty(), "Nothing was built by any of those");

		// A new tick's allowance: the asks above spent this one's
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(!new DesignerAction(7, 0, 0, CELL, 1, Float.NaN, 0, 0, 0, 45, BlockPos.ZERO)
				.apply(player), "A place that is no number is not obeyed");
			helper.assertTrue(!new DesignerAction(7, 99, 0, CELL, 1, 0, 0, 0, 0, 45, BlockPos.ZERO).apply(player),
				"Nor an ask that does not exist");
			helper.assertTrue(DesignerAction.edit(7, DesignerEditor.Op.USE, floor)
				.apply(player), "The designer's own player is obeyed");
			helper.assertTrue(standing(designer, CELL).is(CEBlocks.CYLINDER.get()), "and the cylinder stands");
			helper.assertTrue(!DesignerAction.button(7, DesignerAction.SIZE, 9)
				.apply(player), "A size that does not exist is not obeyed");
			helper.assertTrue(!DesignerAction.button(7, DesignerAction.SIZE, PackSize.EIGHTH.ordinal())
				.apply(player), "and after that many asks in one tick, neither is a good one");
			helper.runAfterDelay(1, () -> {
				helper.assertTrue(DesignerAction.button(7, DesignerAction.SIZE, PackSize.EIGHTH.ordinal())
					.apply(player) && designer.packSize() == PackSize.EIGHTH, "The next tick it is");
				player.setPos(Vec3.atCenterOf(helper.absolutePos(DESIGNER)
					.north(40)));
				helper.assertTrue(!DesignerAction.button(7, DesignerAction.CLEAR, 0)
					.apply(player) && !designer.build()
						.isEmpty(), "A player who has walked away is not obeyed");
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aBrokenDesignerHandsBackWhatItHeld(GameTestHelper helper) throws BlueprintException {
		RecordedBlueprint recorded = recordedTestEngine(helper);
		BenchtopDesignerBlockEntity designer = designer(helper);
		Held held = new Held();
		held.stack = blueprint(recorded);
		DesignerCommands.load(player(helper, GameType.CREATIVE), designer, held);
		designer.stash()
			.setStackInSlot(0, CEItems.PISTON.asStack(3));
		helper.assertTrue(designer.report()
			.reason() == PackRules.Reason.NONE, "An engine stands on it: " + designer.report());

		helper.setBlock(DESIGNER, net.minecraft.world.level.block.Blocks.AIR);
		AABB round = new AABB(helper.absolutePos(DESIGNER)).inflate(3);
		int pistons = 0, cylinders = 0;
		for (ItemEntity item : helper.getLevel()
			.getEntitiesOfClass(ItemEntity.class, round)) {
			if (item.getItem()
				.is(CEItems.PISTON.get()))
				pistons += item.getItem()
					.getCount();
			if (item.getItem()
				.is(CEBlocks.CYLINDER.asItem()))
				cylinders += item.getItem()
					.getCount();
		}
		helper.assertTrue(cylinders > 0, "The build's blocks drop");
		helper.assertTrue(pistons > 3, "with their parts and what was in the stash: " + pistons + " pistons");
		helper.succeed();
	}
}
