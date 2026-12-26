package com.createengines.client;

import static com.createengines.client.VisualSmokeTest.*;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.blueprint.PartPayment;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.content.pack.assembly.PackPlan;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.engine.sim.Tuning;
import com.createengines.gametest.TestEngine;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CEItems;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The benchtop designer's screen in the states a player meets (gradle {@code -PsmokeDesigner}, about two minutes): empty, an engine
 * rated, a faulty engine, a part held over the view, tooltips, close up, from below, and at two window sizes. Part of
 * {@link VisualSmokeTest}, and like it kept out of the jar. The pointer is moved inside the game only, never the desktop's.
 */
final class VisualSmokeTestDesigner {

	private static final BlockPos AT = new BlockPos(10, 1, 8);

	private VisualSmokeTestDesigner() {
	}

	static void run(int start) {
		STEPS.add(new Step(start, () -> {
			Minecraft.getInstance().options.hideGui = false;
			view(10.5, 2.0, 6.0, 0, 30);
			withDesigner(designer -> {
			});
		}));
		open(start + 30);
		point(start + 50, 0.5, 0.35);
		STEPS.add(new Step(start + 60, () -> shot("designer_empty")));
		carry(start + 62, () -> CEBlocks.CYLINDER.asStack(16));
		STEPS.add(new Step(start + 75, () -> shot("designer_empty_held")));
		carry(start + 77, () -> ItemStack.EMPTY);

		// The test engine, fuelled, measured and pointed at
		STEPS.add(new Step(start + 80, () -> withDesigner(designer -> load(designer, pos -> false))));
		point(start + 85, 0.95, 0.05);
		STEPS.add(new Step(start + 100, () -> shot("designer_measuring")));
		STEPS.add(new Step(start + 200, () -> shot("designer_rated")));
		point(start + 202, 0.48, 0.42);
		STEPS.add(new Step(start + 206, () -> shot("designer_pointed")));
		point(start + 207, 0.335, 0.27);
		STEPS.add(new Step(start + 211, () -> shot("designer_pointed_block")));
		point(start + 212, 0.48, 0.42);
		carry(start + 212, () -> CEBlocks.CYLINDER_HEAD.asStack(3));
		STEPS.add(new Step(start + 225, () -> shot("designer_held_block")));
		press(start + 226, org.lwjgl.glfw.GLFW.GLFW_KEY_R);
		STEPS.add(new Step(start + 235, () -> shot("designer_held_block_turned")));
		// Put down for real, seen standing, and taken back
		click(start + 236, 0);
		STEPS.add(new Step(start + 240, () -> shot("designer_placed")));
		// The undo button, the first of the tools
		point(start + 241, 0.556, 0.69);
		click(start + 242, 0);
		point(start + 243, 0.48, 0.42);
		carry(start + 243, () -> CEItems.PISTON.asStack(3));
		STEPS.add(new Step(start + 248, () -> shot("designer_held_part")));
		carry(start + 249, () -> ItemStack.EMPTY);

		// Close up, then from below, then a low layer
		scroll(start + 250, 5);
		STEPS.add(new Step(start + 260, () -> shot("designer_close")));
		scroll(start + 262, -5);
		drag(start + 265, 0, 0, -60);
		STEPS.add(new Step(start + 275, () -> shot("designer_below")));
		drag(start + 277, 0, 40, 60);
		for (int i = 0; i < 7; i++)
			press(start + 280 + i, org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_DOWN);
		STEPS.add(new Step(start + 295, () -> shot("designer_layer")));
		carry(start + 296, () -> CEBlocks.CYLINDER.asStack(3));
		point(start + 297, 0.44, 0.4);
		STEPS.add(new Step(start + 305, () -> shot("designer_layer_held")));
		carry(start + 306, () -> ItemStack.EMPTY);
		for (int i = 0; i < 10; i++)
			press(start + 307 + i, org.lwjgl.glfw.GLFW.GLFW_KEY_PAGE_UP);

		// The hints: the figures in full, a button's, and the list of controls
		point(start + 317, 0.75, 0.3);
		STEPS.add(new Step(start + 319, () -> shot("designer_tip_figures")));
		point(start + 320, 0.7, 0.55);
		STEPS.add(new Step(start + 322, () -> shot("designer_tip_pack")));
		point(start + 323, 0.605, 0.93);
		STEPS.add(new Step(start + 325, () -> shot("designer_tip_help")));

		// A cylinder at fault, blocks that belong to no engine, and what the designer says when it will not do as asked
		STEPS.add(new Step(start + 326, () -> withDesigner(designer -> load(designer, pos -> pos.equals(origin.offset(TestEngine.AIR_INTAKE))))));
		point(start + 327, 0.42, 0.35);
		STEPS.add(new Step(start + 335, () -> shot("designer_fault")));
		STEPS.add(new Step(start + 336, () -> withDesigner(designer -> load(designer,
			pos -> designer.getLevel()
				.getBlockEntity(pos) instanceof CylinderHeadBlockEntity))));
		STEPS.add(new Step(start + 340, () -> server(server -> player(server).displayClientMessage(
			com.createengines.registry.CELang.translate("designer.not_empty")
				.component(), true))));
		STEPS.add(new Step(start + 346, () -> shot("designer_faults")));
		// Their outlines from underneath, where the sheet lies over the build
		drag(start + 347, 0, 0, -60);
		STEPS.add(new Step(start + 352, () -> shot("designer_faults_below")));
		drag(start + 353, 0, 0, 60);

		tabs(start + 356);
		rowsAndDraft(start + 800);
		worn(start + 900);

		// The sizes a player's window gives: the smallest scaled screen there is, and a full high definition one
		STEPS.add(new Step(start + 1040, () -> Minecraft.getInstance()
			.getWindow()
			.setWindowed(1280, 720)));
		over(start + 1045, 190, 10);
		STEPS.add(new Step(start + 1060, () -> shot("designer_1280")));
		STEPS.add(new Step(start + 1062, () -> Minecraft.getInstance()
			.getWindow()
			.setWindowed(640, 480)));
		over(start + 1067, 190, 10);
		STEPS.add(new Step(start + 1080, () -> shot("designer_640")));
		STEPS.add(new Step(start + 1090, () -> Minecraft.getInstance()
			.stop()));
	}

	/** The view's other uses, by their tabs: the curves of every size, then a test run on its sliders. */
	private static void tabs(int start) {
		STEPS.add(new Step(start, () -> withDesigner(designer -> load(designer, pos -> false))));
		over(start + 2, 159, 10);
		click(start + 3, 0);
		STEPS.add(new Step(start + 20, () -> shot("designer_dyno_running")));
		STEPS.add(new Step(start + 300, () -> shot("designer_dyno")));
		// Pinned, then the pointer on the graph
		over(start + 302, 188, 24);
		click(start + 303, 0);
		over(start + 304, 90, 60);
		STEPS.add(new Step(start + 306, () -> shot("designer_dyno_pinned")));
		over(start + 308, 190, 10);
		click(start + 309, 0);
		over(start + 310, 90, 60);
		STEPS.add(new Step(start + 340, () -> shot("designer_run_starting")));
		STEPS.add(new Step(start + 420, () -> shot("designer_run")));
		over(start + 422, 128, 10);
		click(start + 423, 0);
		over(start + 424, 260, 60);
		STEPS.add(new Step(start + 426, () -> shot("designer_tip_flat_out")));
	}

	/** A row being drawn, then a draft: its parts, a search among them, one set down, and the inventory asked back. */
	private static void rowsAndDraft(int start) {
		STEPS.add(new Step(start, () -> withDesigner(designer -> {
			designer.build()
				.clear();
			designer.changed();
		})));
		carry(start + 5, () -> CEBlocks.CYLINDER.asStack(16));
		onScreen(start + 8, screen -> {
			double[] from = guiPoint(screen, 75, 95), to = guiPoint(screen, 140, 105);
			screen.mouseClicked(from[0], from[1], 0);
			screen.mouseDragged(to[0], to[1], 0, to[0] - from[0], to[1] - from[1]);
		});
		over(start + 9, 140, 105);
		STEPS.add(new Step(start + 14, () -> shot("designer_row_drawn")));
		onScreen(start + 16, screen -> screen.mouseReleased(x(screen), y(screen), 0));
		STEPS.add(new Step(start + 24, () -> shot("designer_row_laid")));
		carry(start + 26, () -> ItemStack.EMPTY);
		STEPS.add(new Step(start + 28, () -> withDesigner(designer -> {
			designer.build()
				.clear();
			designer.changed();
		})));
		over(start + 36, 238, 9);
		click(start + 38, 0);
		over(start + 44, 100, 90);
		STEPS.add(new Step(start + 48, () -> shot("designer_draft")));
		over(start + 50, 60, 163);
		click(start + 51, 0);
		onScreen(start + 53, screen -> "cylinder".chars()
			.forEach(letter -> screen.charTyped((char) letter, 0)));
		over(start + 55, 17, 180);
		STEPS.add(new Step(start + 58, () -> shot("designer_draft_search")));
		click(start + 60, 0);
		over(start + 62, 100, 95);
		STEPS.add(new Step(start + 66, () -> shot("designer_draft_held")));
		click(start + 68, 0);
		over(start + 70, 130, 100);
		click(start + 72, 0);
		STEPS.add(new Step(start + 80, () -> shot("designer_draft_placed")));
		over(start + 82, 271, 9);
		STEPS.add(new Step(start + 86, () -> shot("designer_tip_buy")));
		over(start + 88, 300, 9);
		click(start + 90, 0);
		STEPS.add(new Step(start + 96, () -> shot("designer_draft_bag")));
	}

	/** An engine that has run a while in the wear mode: worn parts pointed at and listed, then a thrown rod. */
	private static void worn(int start) {
		STEPS.add(new Step(start, () -> withDesigner(designer -> {
			Tuning.wearMode = true;
			designer.build()
				.clear();
			// Out of the draft the pictures before were of
			com.createengines.content.pack.designer.DesignerCommands.draft(player(designer.getLevel()
				.getServer()), designer, false);
			load(designer, pos -> false);
			wear(designer, 0.24, 0.62, false);
		})));
		press(start + 4, org.lwjgl.glfw.GLFW.GLFW_KEY_F);
		// The head: its gasket is the light wear, and later it is what the rod went through
		over(start + 6, 101, 64);
		STEPS.add(new Step(start + 70, () -> shot("designer_worn")));
		over(start + 72, 260, 60);
		STEPS.add(new Step(start + 78, () -> shot("designer_tip_worn")));
		STEPS.add(new Step(start + 80, () -> withDesigner(designer -> wear(designer, 0.24, 0.62, true))));
		over(start + 82, 101, 64);
		STEPS.add(new Step(start + 96, () -> shot("designer_rod_thrown")));
		STEPS.add(new Step(start + 98, () -> Tuning.wearMode = false));
	}

	private static void wear(BenchtopDesignerBlockEntity designer, double light, double heavy, boolean thrown) {
		for (BlockPos pos : designer.build()
			.blocks()) {
			var entity = designer.build()
				.level()
				.getBlockEntity(pos);
			if (entity instanceof CylinderBlockEntity body) {
				body.fitPiston(light);
				body.fitRod(heavy);
				if (thrown)
					body.throwRod();
			} else if (entity instanceof CylinderHeadBlockEntity head) {
				head.addGasketWear(light);
				if (thrown)
					head.breakHead();
			}
		}
		designer.changed();
	}

	/** Where a place on the designer's screen, from its corner, is on the whole screen. */
	private static double[] guiPoint(Screen screen, double x, double y) {
		var gui = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) screen;
		return new double[] {gui.getGuiLeft() + x, gui.getGuiTop() + y};
	}

	/** {@link #point}, in places of the designer's screen. */
	private static void over(int tick, double x, double y) {
		onScreen(tick, screen -> {
			Minecraft minecraft = Minecraft.getInstance();
			double[] at = guiPoint(screen, x, y);
			pointer("xpos", at[0] * minecraft.getWindow()
				.getScreenWidth() / screen.width);
			pointer("ypos", at[1] * minecraft.getWindow()
				.getScreenHeight() / screen.height);
		});
	}

	/** Runs {@code task} on the designer the pictures are of, on the server, setting it down first if need be. */
	static void withDesigner(Consumer<BenchtopDesignerBlockEntity> task) {
		server(server -> {
			var level = server.overworld();
			BlockPos at = origin.offset(AT);
			if (!level.getBlockState(at)
				.is(CEPackBlocks.BENCHTOP_DESIGNER.get()))
				level.setBlock(at, CEPackBlocks.BENCHTOP_DESIGNER.getDefaultState(), 3);
			if (level.getBlockEntity(at) instanceof BenchtopDesignerBlockEntity designer)
				task.accept(designer);
		});
	}

	/** The test engine, fuelled, without its motor and whatever else is {@code left} out. */
	private static void load(BenchtopDesignerBlockEntity designer, java.util.function.Predicate<BlockPos> left) {
		var level = (net.minecraft.server.level.ServerLevel) designer.getLevel();
		List<BlockPos> blocks = VisualSmokeTestScenes.engineBlocks(level);
		blocks.removeIf(left);
		designer.build()
			.load(PackedDesign.capture(level, blocks), new BlockPos(4, 0, 6));
		for (BlockPos pos : designer.build()
			.blocks())
			if (designer.build()
				.level()
				.getBlockEntity(pos) instanceof CylinderHeadBlockEntity head)
				head.tank()
					.fill(new FluidStack(CEFluids.DIESEL.get()
						.getSource(), 250), IFluidHandler.FluidAction.EXECUTE);
		designer.changed();
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList()
			.getPlayers()
			.get(0);
	}

	static void open(int tick) {
		STEPS.add(new Step(tick, () -> server(server -> {
			BlockPos at = origin.offset(AT);
			ServerPlayer player = player(server);
			// Something in the pockets, so the slots are seen with items in them
			player.getInventory()
				.setItem(0, CEBlocks.CYLINDER.asStack(12));
			player.getInventory()
				.setItem(1, CEItems.PISTON.asStack(8));
			player.getInventory()
				.setItem(9, new ItemStack(Blocks.STONE, 64));
			player.getInventory()
				.setItem(10, assembly(server.overworld()));
			server.overworld()
				.getBlockState(at)
				.useWithoutItem(server.overworld(), player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
		})));
	}

	/** An engine a Deployer line has just begun: its slot shows the part it takes next. */
	private static ItemStack assembly(net.minecraft.server.level.ServerLevel level) {
		PackedDesign design = PackedDesign.capture(level, VisualSmokeTestScenes.engineBlocks(level));
		PartPayment bill = new PartPayment();
		bill.add(CEBlocks.CYLINDER.asStack());
		bill.add(CEBlocks.CYLINDER_HEAD.asStack());
		return PackPlan.assembly(PackPlan.write(PackedEngineBlockEntity.packedTag(design, PackSize.HALF,
			PackedEngine.casing(level, design, PackSize.HALF)), bill));
	}

	/** Puts a stack on the cursor. */
	static void carry(int tick, Supplier<ItemStack> stack) {
		STEPS.add(new Step(tick, () -> server(server -> {
			player(server).containerMenu.setCarried(stack.get());
			player(server).containerMenu.broadcastChanges();
		})));
	}

	/** Holds the game's pointer over a place of the window, as shares of its width and height. The desktop's pointer stays put. */
	static void point(int tick, double across, double down) {
		STEPS.add(new Step(tick, () -> {
			Minecraft minecraft = Minecraft.getInstance();
			pointer("xpos", across * minecraft.getWindow()
				.getScreenWidth());
			pointer("ypos", down * minecraft.getWindow()
				.getScreenHeight());
		}));
	}

	private static void pointer(String field, double value) {
		try {
			var place = MouseHandler.class.getDeclaredField(field);
			place.setAccessible(true);
			place.setDouble(Minecraft.getInstance().mouseHandler, value);
		} catch (ReflectiveOperationException e) {
			CreateEngines.LOGGER.warn("The pointer could not be moved", e);
		}
	}

	private static double x(Screen screen) {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.mouseHandler.xpos() * screen.width / minecraft.getWindow()
			.getScreenWidth();
	}

	private static double y(Screen screen) {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.mouseHandler.ypos() * screen.height / minecraft.getWindow()
			.getScreenHeight();
	}

	private static void onScreen(int tick, Consumer<Screen> task) {
		STEPS.add(new Step(tick, () -> {
			Screen screen = Minecraft.getInstance().screen;
			if (screen != null)
				task.accept(screen);
		}));
	}

	private static void press(int tick, int key) {
		onScreen(tick, screen -> screen.keyPressed(key, 0, 0));
	}

	private static void scroll(int tick, int notches) {
		onScreen(tick, screen -> screen.mouseScrolled(x(screen), y(screen), 0, notches));
	}

	static void click(int tick, int button) {
		onScreen(tick, screen -> {
			screen.mouseClicked(x(screen), y(screen), button);
			screen.mouseReleased(x(screen), y(screen), button);
		});
	}

	/** A picture without the advancements the items in the player's pockets earn lying over the screen. */
	static void shot(String name) {
		Minecraft.getInstance()
			.getToasts()
			.clear();
		VisualSmokeTest.shot(name);
	}

	private static void drag(int tick, int button, double across, double down) {
		onScreen(tick, screen -> {
			double x = x(screen), y = y(screen);
			screen.mouseClicked(x, y, button);
			screen.mouseDragged(x + across, y + down, button, across, down);
			screen.mouseReleased(x + across, y + down, button);
		});
	}
}
