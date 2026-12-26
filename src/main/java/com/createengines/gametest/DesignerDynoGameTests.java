package com.createengines.gametest;

import static com.createengines.gametest.DesignerEditorGameTests.designer;
import static com.createengines.gametest.DesignerEditorGameTests.loadFuelled;

import java.util.UUID;

import com.createengines.CreateEngines;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerCommands;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerRun;
import com.createengines.engine.blueprint.BlueprintException;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The benchtop designer's runs of a build: every size on the dynamometer and soaked, and the test run a player drives. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DesignerDynoGameTests {

	private static final int MENU = 11;

	@GameTest(template = "empty_large", timeoutTicks = 800)
	public static void everySizeOfAFuelledBuildIsRunAndSaysWhatHeatLeavesIt(GameTestHelper helper) throws BlueprintException {
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, BlueprintRigs.recordedTestEngineSmall(helper));
		EveryTick.run(helper, designer::watch);
		helper.succeedWhen(() -> {
			DesignerReport report = designer.report();
			for (PackSize size : PackSize.values()) {
				DesignerRun run = report.run(size.ordinal());
				helper.assertTrue(run.figures() != null, "Every size is run: " + report);
				helper.assertTrue(run.held() > 0 && run.held() <= 1 && run.temperature() > 0, "and soaked: " + run);
			}
			helper.assertTrue(report.run(PackSize.EIGHTH.ordinal())
				.figures()
				.peakPower() < report.run(PackSize.HALF.ordinal())
					.figures()
					.peakPower(),
				"A smaller pack makes less");
			helper.assertTrue(report.figures()
				.peakTorque() == report.run(designer.packSize()
					.ordinal())
					.figures()
					.peakTorque(),
				"The pane's figures are those of the size set");
			helper.assertTrue(DesignerReport.load(report.save())
				.runs()
				.equals(report.runs()), "A screen is told of the same curves");
		});
	}

	/** Uses one of {@code held} on the east face of the block at {@code cell}, as a player building out from it does. */
	private static void placeEastOf(GameTestHelper helper, Player player, BenchtopDesignerBlockEntity designer, BlockPos cell,
		ItemStack held) {
		ItemStack[] hand = {held};
		DesignerEditor.apply(player, helper.getLevel(), designer.getBlockPos(), designer.build(), DesignerEditor.Op.USE,
			new DesignerEditor.Aim(cell, Direction.EAST, new Vec3(1, 0.5, 0.5), -90, 0), new DesignerEditor.Hand() {
				@Override
				public ItemStack get() {
					return hand[0];
				}

				@Override
				public void set(ItemStack stack) {
					hand[0] = stack;
				}
			}, drop -> {
			});
		designer.changed();
	}

	private static BlockPos head(BenchtopDesignerBlockEntity designer) {
		for (BlockPos at : designer.build()
			.blocks())
			if (designer.build()
				.level()
				.getBlockEntity(at) instanceof CylinderHeadBlockEntity)
				return DesignerGrid.cellOf(at);
		throw new AssertionError("No head on the designer");
	}

	@GameTest(template = "empty_large", timeoutTicks = 800)
	public static void aTankPipedToTheHeadIsFuelEnoughToRateTheBuild(GameTestHelper helper) throws BlueprintException {
		BenchtopDesignerBlockEntity designer = designer(helper);
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		ItemStack blueprint = new ItemStack(CEItems.BLUEPRINT.get());
		blueprint.set(CEComponents.BLUEPRINT.get(), BlueprintRigs.recordedTestEngineSmall(helper));
		ItemStack[] hand = {blueprint};
		player.setPos(Vec3.atCenterOf(designer.getBlockPos()
			.north(2)));
		DesignerCommands.load(player, designer, new DesignerEditor.Hand() {
			@Override
			public ItemStack get() {
				return hand[0];
			}

			@Override
			public void set(ItemStack stack) {
				hand[0] = stack;
			}
		});
		BlockPos pipe = head(designer).east();
		placeEastOf(helper, player, designer, pipe.west(), AllBlocks.FLUID_PIPE.asStack());
		placeEastOf(helper, player, designer, pipe, AllBlocks.FLUID_TANK.asStack());
		helper.assertTrue(!designer.report()
			.fuelled(), "An empty tank is no fuel");
		FluidTankBlockEntity tank = (FluidTankBlockEntity) designer.build()
			.level()
			.getBlockEntity(DesignerGrid.at(pipe.east()));
		tank.getTankInventory()
			.fill(new FluidStack(CEFluids.DIESEL.get()
				.getSource(), 4000), FluidAction.EXECUTE);
		designer.changed();
		helper.assertTrue(designer.report()
			.fuelled(), "A tank piped to the head is");
		EveryTick.run(helper, designer::watch);
		helper.succeedWhen(() -> {
			helper.assertTrue(designer.report()
				.figures() != null && designer.report()
					.figures()
					.peakTorque() > 0, "and the engine is rated on it: " + designer.report());
			helper.assertTrue(fuelInHeads(designer) == 0 && tank.getTankInventory()
				.getFluidAmount() == 4000, "with none of it used");
		});
	}

	private static int fuelInHeads(BenchtopDesignerBlockEntity designer) {
		int total = 0;
		for (BlockPos at : designer.build()
			.blocks())
			if (designer.build()
				.level()
				.getBlockEntity(at) instanceof CylinderHeadBlockEntity head)
				total += head.tank()
					.getFluidAmount();
		return total;
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aTestRunGoesOnWhileItIsAskedForAndUsesNothingUp(GameTestHelper helper) throws BlueprintException {
		BenchtopDesignerBlockEntity designer = designer(helper);
		loadFuelled(helper, designer, BlueprintRigs.recordedTestEngineSmall(helper));
		ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "trier"));
		player.setPos(Vec3.atCenterOf(designer.getBlockPos()
			.north(2)));
		player.containerMenu = BenchtopDesignerMenu.server(MENU, player.getInventory(), designer);
		int fuel = fuelInHeads(designer);
		for (int tick = 1; tick <= 120; tick += 10)
			helper.runAtTickTime(tick, () -> DesignerAction.tryOut(MENU, true, 1, 0.5f)
				.apply(player));
		helper.runAtTickTime(110, () -> {
			helper.assertTrue(designer.trying(), "The build is being tried");
			helper.assertTrue(fuelInHeads(designer) == fuel && !designer.build()
				.isEmpty(), "and none of its fuel is burnt");
		});
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(!designer.trying(), "Not asked for, it stops");
			helper.succeed();
		});
	}
}
