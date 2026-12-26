package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.content.pack.BenchtopDesigner;
import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.assembly.EnginePlanItem;
import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.BenchtopDesignerMenu;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerBuild;
import com.createengines.content.pack.designer.DesignerDials;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.content.pack.designer.DesignerLinks;
import com.createengines.content.pack.designer.DesignerPlacing;
import com.createengines.content.pack.designer.DesignerReport;
import com.createengines.content.pack.designer.DesignerTurns;
import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.content.pack.designer.DraftPalette;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CELang;
import com.createengines.registry.CEPackBlocks;
import com.createengines.registry.CEPackItems;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.foundation.gui.AllIcons;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;

import net.minecraft.network.chat.Component;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Benchtop Designer's editor: the build in the view, the designer's verdict and the jobs beside it, the player's inventory, the
 * tools and the stash below. The stack on the cursor is what an edit uses, and a block on it is shown where it would go before it is
 * put there. What each button and key does is in {@code designer.screen.help}. Every edit is made by the server.
 */
public class BenchtopDesignerScreen extends AbstractContainerScreen<BenchtopDesignerMenu> {

	/** The least a scaled window can be, all of it used. */
	private static final int WIDTH = 320;
	private static final int HEIGHT = 240;
	private static final int VIEW_X = 7, VIEW_Y = 17, VIEW_WIDTH = 198, VIEW_HEIGHT = 136;
	private static final int PANEL_X = 222, PANEL_WIDTH = 91;
	private static final int TOOLS_X = 176, TOOLS_Y = 157, TOOL = 18;
	/** Pixels the mouse moves before a press is a drag, not a click. */
	private static final double DRAG = 3;
	/** Steps of a dial for a notch of the wheel with shift held as well. */
	private static final int BIG_STEP = 6;
	/** Ticks the Clear button waits for its second click. */
	private static final int SURE_FOR = 60;

	/** What the view shows: the build to work on, its dynamometer's graph, or a test run of it. */
	private enum Mode {
		BUILD, DYNO, RUN
	}

	/** Where each player left the camera, so that opening the designer again carries on from there. */
	private record Left(BlockPos designer, DesignerCamera camera, int layer) {
	}

	private static @Nullable Left left;

	private DesignerViewport view;
	private DesignerPanel panel;
	private DesignerLayers layers;
	private final List<DesignerButton> buttons = new ArrayList<>();
	private int drawn = -1;
	/** The parts of the build that want servicing, worst first. */
	private List<DesignerWear> wear = List.of();
	private int sure;
	private Mode mode = Mode.BUILD;
	private DesignerDyno dyno;
	private DesignerRunControls run;

	/** A draft's parts, and whether the player's own inventory is shown in their place. */
	private final DesignerParts parts = new DesignerParts(
		item -> PacketDistributor.sendToServer(DesignerAction.hold(this.menu.containerId, item)));
	private EditBox search;
	private boolean bag;

	/** The button held down over the view, or -1; and how far the mouse has moved since. */
	private int pressed = -1;
	private double moved;
	private @Nullable DesignerRow row;

	/** How far the held block has been turned from the way it would stand by itself, and for which item. */
	private int turns;
	private ItemStack turned = ItemStack.EMPTY;
	/** Which dial of the block pointed at the wheel moves. */
	private int dial;
	private @Nullable BlockPos dialled;

	public BenchtopDesignerScreen(BenchtopDesignerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = WIDTH;
		imageHeight = HEIGHT;
		titleLabelX = 9;
		titleLabelY = 6;
		DesignerNotes.clear();
	}

	private BenchtopDesignerBlockEntity designer() {
		return menu.designer();
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		// Only the designer's name: the inventory needs none, and there is no room for one
		graphics.drawString(font, title, titleLabelX, titleLabelY, DesignerSkin.TEXT, false);
	}

	@Override
	protected void init() {
		super.init();
		BlockPos at = designer().getBlockPos();
		Left before = left != null && left.designer()
			.equals(at) ? left : null;
		DesignerCamera camera = view != null ? view.camera : before != null ? before.camera() : DesignerViewport.newCamera();
		int layer = view != null ? view.layer() : before != null ? before.layer() : -1;
		boolean fresh = view == null && before == null;
		view = new DesignerViewport(leftPos + VIEW_X, topPos + VIEW_Y, VIEW_WIDTH, VIEW_HEIGHT, camera, layer);
		layers = new DesignerLayers(leftPos + VIEW_X + VIEW_WIDTH + 2, topPos + VIEW_Y, 8, VIEW_HEIGHT, view);
		dyno = new DesignerDyno(at, view.x, view.y, view.width, view.height);
		run = new DesignerRunControls(menu.containerId, view.x, view.y + view.height, view.width, run);
		drawn = -1;
		refresh();
		if (fresh)
			view.frame();
		keep();

		buttons.clear();
		int x = leftPos + PANEL_X, y = topPos + VIEW_Y - 1;
		for (Mode each : Mode.values()) {
			String key = "mode." + each.name()
				.toLowerCase(Locale.ROOT);
			tab(leftPos + 113 + each.ordinal() * 31, topPos + 4, 30, label(key), () -> label(key + ".tip"), () -> show(each))
				.lit(() -> mode == each);
		}
		DesignerButton pin = tab(leftPos + VIEW_X + VIEW_WIDTH - 34, topPos + VIEW_Y + 1, 33, label("pin"), () -> label("tip.pin"),
			() -> dyno.pin(designer().report(), designer().packSize()));
		pin.lit(() -> dyno.pinned())
			.shown(() -> mode == Mode.DYNO);
		for (PackSize size : PackSize.values())
			text(x + size.ordinal() * 31, y, 29, Component.literal(BenchtopDesigner.sizeName(size)), () -> sizeHint(size),
				() -> send(DesignerAction.SIZE, size.ordinal())).lit(() -> designer().packSize() == size);
		panel = new DesignerPanel(x + 1, y + 17, PANEL_WIDTH - 2, 89);
		int low = y + 109;
		text(x, low, 45, label("pack"), () -> label(designer().drafting() ? "tip.pack.draft" : designer().report()
			.packs() ? "tip.pack" : "tip.pack.not", new ItemStack(CEPackItems.casing(designer().packSize())).getHoverName()),
			() -> send(DesignerAction.PACK, 0)).when(() -> designer().report()
				.packs() && !designer().drafting());
		text(x + 46, low, 45, label("print"), () -> label(designer().report()
			.packs() ? "tip.print" : "tip.pack.not", ""), () -> send(DesignerAction.PRINT, 0)).when(() -> designer().report()
				.packs());
		text(x, low + 15, 45, label("load"), () -> label("tip.load"), () -> send(DesignerAction.LOAD, 0)).when(() -> loadable(held()));
		text(x + 46, low + 15, 45, label("record"), () -> label("tip.record"), () -> send(DesignerAction.RECORD, 0))
			.when(() -> menu.getCarried()
				.getItem() instanceof BlueprintItem && designer().report()
					.cylinders() > 0);
		draftButtons(x, topPos + 3);
		search = addRenderableWidget(parts.place(font, leftPos + BenchtopDesignerMenu.PLAYER_X, topPos + BenchtopDesignerMenu.PLAYER_Y - 1));
		pockets();
		tools();
	}

	/** Above the size buttons: begin or end a draft, buy what it holds, and reach the inventory it covers. */
	private void draftButtons(int x, int y) {
		tab(x, y, 33, label("draft"), () -> label(!designer().drafting() ? designer().report()
			.empty() ? "tip.draft" : "tip.draft.not_empty" : designer().report()
				.empty() ? "tip.draft.leave" : "tip.draft.buy_first"),
			() -> send(DesignerAction.DRAFT, designer().drafting() ? 0 : 1)).when(() -> designer().report()
				.empty())
				.lit(() -> designer().drafting());
		tab(x + 35, y, 28, label("buy"), () -> label("tip.buy"), () -> send(DesignerAction.DRAFT, 0))
			.shown(() -> designer().drafting() && !designer().report()
				.empty());
		tab(x + 65, y, 26, label("bag"), () -> label("tip.bag"), () -> {
			bag = !bag;
			pockets();
		}).lit(() -> bag)
			.shown(() -> designer().drafting());
	}

	/** While drafting the parts stand where the inventory does, unless it is asked for. */
	private void pockets() {
		boolean covered = designer().drafting() && !bag;
		menu.hidePockets(covered);
		search.visible = covered;
		if (!covered && getFocused() == search)
			setFocused(null);
	}

	/** A small button of the title row or the view's corner. */
	private DesignerButton tab(int x, int y, int width, Component text, Supplier<Component> hint, Runnable press) {
		DesignerButton button = addRenderableWidget(new DesignerButton(x, y, width, 12, text, null, hint, press));
		buttons.add(button);
		return button;
	}

	/** Turns the view to another of its uses; the test run stops when it is left. */
	private void show(Mode chosen) {
		if (mode == Mode.RUN && chosen != Mode.RUN)
			run.stop();
		mode = chosen;
		row = null;
		pressed = -1;
	}

	@Override
	public void removed() {
		if (mode == Mode.RUN)
			run.stop();
		super.removed();
	}

	private void tools() {
		tool(0, 0, AllIcons.I_CONFIG_RESET, "undo", () -> send(DesignerAction.UNDO, 0)).when(() -> designer().canUndo());
		tool(1, 0, AllIcons.I_REFRESH, "redo", () -> send(DesignerAction.REDO, 0)).when(() -> designer().canRedo());
		tool(0, 1, AllIcons.I_PRIORITY_LOW, "layer_down", () -> layer(-1));
		tool(1, 1, AllIcons.I_PRIORITY_HIGH, "layer_up", () -> layer(1)).when(() -> view.layer() >= 0);
		tool(0, 2, AllIcons.I_TARGET, "frame", this::frame);
		tool(1, 2, AllIcons.I_TOOL_ROTATE, "corner", () -> view.camera.nextCorner());
		buttons.add(addRenderableWidget(new DesignerButton(leftPos + TOOLS_X, topPos + TOOLS_Y + 3 * (TOOL + 1), TOOL, TOOL, label("clear"),
			AllIcons.I_TRASH, () -> label(sure > 0 ? "tip.clear.sure" : "tip.clear"), this::clear).when(() -> !designer().report()
				.empty())
				.lit(() -> sure > 0)));
		buttons.add(addRenderableWidget(new DesignerButton(leftPos + TOOLS_X + TOOL + 2, topPos + TOOLS_Y + 3 * (TOOL + 1), TOOL, TOOL,
			Component.literal("?"), null, () -> label("help"), () -> {
			})));
	}

	private DesignerButton tool(int column, int line, AllIcons icon, String key, Runnable press) {
		DesignerButton button = addRenderableWidget(new DesignerButton(leftPos + TOOLS_X + column * (TOOL + 2),
			topPos + TOOLS_Y + line * (TOOL + 1), TOOL, TOOL, label(key), icon, () -> label("tip." + key), press));
		buttons.add(button);
		return button;
	}

	private DesignerButton text(int x, int y, int width, Component text, Supplier<Component> hint, Runnable press) {
		DesignerButton button = addRenderableWidget(new DesignerButton(x, y, width, 14, text, null, hint, press));
		buttons.add(button);
		return button;
	}

	/** What a size does to the engine inside, the line goggles give a pack. */
	private static Component sizeHint(PackSize size) {
		PackSize.Figures figures = CEDataMaps.packFigures(size);
		return CELang.translate("goggles.pack.figures", Math.round(figures.output() * 100), Math.round((figures.fuel() - 1) * 100),
			Math.round(figures.cooling() * 100))
			.component();
	}

	private static Component label(String key, Object... args) {
		return CELang.translate("designer.screen." + key, args)
			.component();
	}

	private void send(int kind, int argument) {
		PacketDistributor.sendToServer(DesignerAction.button(menu.containerId, kind, argument));
	}

	/** What an edit uses: the stack on the cursor, or while drafting the part picked. */
	private ItemStack held() {
		ItemStack carried = menu.getCarried();
		if (!designer().drafting())
			return carried;
		// A draft is built from the parts alone; a design may still be loaded onto it from the cursor
		if (carried.isEmpty())
			return parts.held();
		return loadable(carried) ? carried : ItemStack.EMPTY;
	}

	/** Whether a click with this lays a whole design on the designer. */
	private static boolean loadable(ItemStack stack) {
		return stack.getItem() instanceof BlueprintItem && BlueprintItem.recorded(stack) != null || stack.getItem() instanceof EnginePlanItem
			|| stack.is(CEPackBlocks.PACKED_ENGINE.asItem());
	}

	/** Clearing gives everything back, but it is a whole engine: it takes a second click. */
	private void clear() {
		if (sure > 0)
			send(DesignerAction.CLEAR, 0);
		sure = sure > 0 ? 0 : SURE_FOR;
	}

	private void frame() {
		view.frame();
	}

	private void layer(int by) {
		view.step(by);
		keep();
	}

	private void keep() {
		left = new Left(designer().getBlockPos(), view.camera, view.layer());
	}

	private void refresh() {
		if (drawn != designer().sent() && minecraft != null && minecraft.level != null) {
			boolean stood = view.box() != null;
			boolean first = drawn < 0;
			drawn = designer().sent();
			view.show(DesignerBuild.view(designer().seen(), minecraft.level));
			wear = DesignerWear.of(view.build());
			// A design loaded onto an empty designer is brought into view; one being built is left where the player has it
			if (!first && !stood && designer().report()
				.cylinders() > 0)
				view.frame();
		}
	}

	private DesignerEditor.@Nullable Aim aim(double mouseX, double mouseY) {
		return view.aim(mouseX, mouseY, held().getItem() instanceof BlockItem && !loadable(held()));
	}

	/** Whether a click runs the held belt or chain to the block pointed at, rather than setting a block down. */
	private boolean links(DesignerEditor.@Nullable Aim aim) {
		BlockState state = aim == null ? null : view.standing(aim.cell());
		return state != null && DesignerLinks.joins(held(), state);
	}

	/** An aim that puts the block straight in the cell it would go in, as every block of a row is. */
	private static DesignerEditor.Aim inCell(DesignerEditor.Aim aim, BlockPos cell) {
		return new DesignerEditor.Aim(cell, aim.face(), new Vec3(0.5, 0.5, 0.5), aim.yaw(), aim.pitch());
	}

	/** The held block where a click would put it, or null when there is none to put or nowhere to put it. */
	private @Nullable DesignerPlacing placing(DesignerEditor.@Nullable Aim aim) {
		if (aim == null || view.build() == null || minecraft == null || minecraft.player == null || loadable(held()) || links(aim))
			return null;
		try {
			DesignerPlacing placing = DesignerPlacing.of(view.build(), minecraft.player, held(), aim, turns());
			if (placing != null && placing.fits() && hasShiftDown())
				placing = DesignerPlacing.of(view.build(), minecraft.player, held(), inCell(aim, placing.cell()), turns());
			return placing;
		} catch (RuntimeException e) {
			// A block of another mod that cannot be asked on this side: the server still decides, there is only no preview
			return null;
		}
	}

	private int turns() {
		if (!ItemStack.isSameItem(turned, held())) {
			turned = held().copy();
			turns = 0;
		}
		return turns;
	}

	private void edit(DesignerEditor.Op op, DesignerEditor.@Nullable Aim aim, int argument) {
		if (aim != null)
			PacketDistributor.sendToServer(DesignerAction.edit(menu.containerId, op, aim, argument));
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		refresh();
		DesignerReport report = designer().report();
		DesignerSkin.frame(graphics, leftPos, topPos, imageWidth, imageHeight);
		for (Slot slot : menu.slots)
			if (slot.isActive())
				DesignerSkin.slot(graphics, leftPos + slot.x, topPos + slot.y, slot.index < BenchtopDesignerBlockEntity.STASH_SLOTS);
		if (search.visible)
			parts.render(graphics, mouseX, mouseY);
		DesignerSkin.sunk(graphics, view.x, view.y, view.width, view.height);
		layers.render(graphics);
		panel.render(graphics, font, report, designer().packSize(), view.box(), wear);
		if (mode == Mode.DYNO) {
			dyno.render(graphics, font, report, designer().packSize());
			DesignerNotes.render(graphics, font, view.x, view.y, view.width);
			return;
		}
		if (mode == Mode.RUN) {
			view.turn(run.shaft());
			view.render(graphics, font, new DesignerViewport.Marks(null, List.of(), List.of(), List.of(), false, List.of()));
			run.render(graphics, font, report);
			DesignerNotes.render(graphics, font, view.x, view.y, view.width);
			return;
		}
		view.turn(0);

		boolean drawing = row != null && row.length() > 1;
		DesignerEditor.Aim aim = drawing || pressed >= 0 && moved > DRAG && row == null ? null : row != null ? row.aim : aim(mouseX, mouseY);
		List<DesignerPlacing> ghosts = drawing ? rowGhosts(row) : ghost(placing(aim));
		List<BlockPos> marked = new ArrayList<>();
		boolean asked = panel.holds(mouseX, mouseY);
		// A half-built engine is one long list of what is not there yet: nothing is marked until there is an engine to speak of
		if (report.reason() != PackRules.Reason.NO_ENGINE) {
			marked.addAll(report.offenders());
			marked.addAll(report.faulty());
			// What has failed is a fault; what is only worn is shown when the pane that counts it is pointed at
			for (DesignerWear part : wear)
				if (asked || part.kind()
					.failure())
					marked.add(part.cell());
		}
		view.render(graphics, font, new DesignerViewport.Marks(aim == null ? null : aim.cell(), ghosts,
			drawing && ghosts.isEmpty() ? row.cells() : List.of(), marked, asked, designer().linked()));
		caption(graphics, aim, ghosts.isEmpty() ? null : ghosts.get(0), drawing ? row.length() : 1);
		DesignerNotes.render(graphics, font, view.x, view.y, view.width);
	}

	private static List<DesignerPlacing> ghost(@Nullable DesignerPlacing placing) {
		return placing == null ? List.of() : List.of(placing);
	}

	/** The held block in every cell of a row that lays new ones; none for a row that only uses what is held on what stands. */
	private List<DesignerPlacing> rowGhosts(DesignerRow drawn) {
		if (!(held().getItem() instanceof BlockItem) || view.standing(drawn.from) != null)
			return List.of();
		List<DesignerPlacing> placings = new ArrayList<>();
		for (BlockPos cell : drawn.cells()) {
			DesignerPlacing placing = view.standing(cell) != null ? null : placing(inCell(drawn.aim, cell));
			if (placing != null)
				placings.add(placing);
		}
		return placings;
	}

	/** The line along the bottom of the view: what is pointed at and what is wrong with it, or what a click would do. */
	private void caption(GuiGraphics graphics, DesignerEditor.@Nullable Aim aim, @Nullable DesignerPlacing placing, int row) {
		Component text;
		int colour = DesignerSkin.TEXT;
		if (row > 1)
			text = label("row", row, held().getHoverName());
		else if (loadable(held()) && view.holds(mouseX(), mouseY()))
			text = label("click_loads");
		else if (links(aim))
			text = label(linkHint(aim.cell()));
		else if (placing != null) {
			text = label(placing.fits() ? "places" : "blocked", held().getHoverName());
			if (!placing.fits())
				colour = DesignerSkin.WARN;
			else if (DesignerTurns.ways(placing.state()) > 1)
				text = text.copy()
					.append(label("turns"));
		} else {
			BlockState state = aim == null ? null : view.standing(aim.cell());
			if (state == null) {
				if (view.layer() < 0)
					return;
				text = label("layer", view.layer() + 1);
				colour = DesignerSkin.DIM;
			} else {
				text = state.getBlock()
					.getName();
				List<Component> faults = DesignerPanel.faultsIn(designer().report(), aim.cell());
				if (designer().report()
					.offenders()
					.contains(aim.cell()) || !faults.isEmpty())
					colour = DesignerSkin.WARN;
				if (!faults.isEmpty())
					text = text.copy()
						.append(": ")
						.append(faults.get(0));
				DesignerWear part = DesignerWearText.worstIn(wear, aim.cell());
				// Ctrl is held to set a dial, so its reading takes the line then
				Component dials = part == null || hasControlDown() ? dials(aim.cell()) : null;
				if (part != null && !hasControlDown() && (faults.isEmpty() || part.kind()
					.failure())) {
					text = DesignerWearText.said(part);
					if (!part.kit() || part.kind()
						.failure())
						colour = DesignerSkin.WARN;
				}
				if (dials != null)
					text = text.copy()
						.append(" - ")
						.append(dials);
			}
		}
		graphics.fill(view.x, view.y + view.height - 11, view.x + view.width, view.y + view.height, 0xB0141216);
		DesignerSkin.cut(graphics, font, text, view.x + 3, view.y + view.height - 9, view.width - 6, colour);
	}

	/** What a click on this block does with the belt or chain in hand. */
	private String linkHint(BlockPos cell) {
		List<BlockPos> linked = designer().linked();
		if (linked.isEmpty())
			return "link.start";
		if (cell.equals(linked.get(linked.size() - 1)))
			return "link.back";
		return !(held().getItem() instanceof BeltConnectorItem) && cell.equals(linked.get(0)) ? "link.close" : "link.on";
	}

	/** The dial the wheel would move, and where it stands. */
	private @Nullable Component dials(BlockPos cell) {
		List<DesignerDials.Set> dials = dialsOf(cell);
		if (dials.isEmpty())
			return null;
		var box = dials.get(chosen(cell, dials.size()))
			.box();
		Component said = Component.literal(box.label.getString() + " " + box.formatValue());
		return dials.size() == 1 ? said : said.copy()
			.append(label("more_dials"));
	}

	private List<DesignerDials.Set> dialsOf(BlockPos cell) {
		return view.build() == null ? List.of() : DesignerDials.on(view.build(), DesignerGrid.at(cell));
	}

	private int chosen(BlockPos cell, int of) {
		if (!cell.equals(dialled)) {
			dialled = cell;
			dial = 0;
		}
		return Math.floorMod(dial, of);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		buttons.forEach(DesignerButton::check);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		if (!menu.getCarried()
			.isEmpty())
			return;
		// A part held over the view rides beside the mouse, as a stack on the cursor would
		if (designer().drafting() && mode == Mode.BUILD && view.holds(mouseX, mouseY) && !held().isEmpty())
			graphics.renderItem(held(), mouseX + 6, mouseY + 6);
		List<Component> said = List.of();
		for (DesignerButton button : buttons)
			if (button.under(mouseX, mouseY))
				said = List.of(button.hint());
		if (search.visible && parts.holds(mouseX, mouseY))
			said = parts.tooltip(mouseX, mouseY);
		else if (panel.holds(mouseX, mouseY))
			said = panel.tooltip(designer().report(), designer().packSize(), view.box(), wear);
		else if (said.isEmpty() && mode == Mode.DYNO && view.holds(mouseX, mouseY))
			said = dyno.tooltip(designer().report(), designer().packSize(), mouseX, mouseY);
		else if (layers.holds(mouseX, mouseY))
			said = List.of(layers.hint(mouseY));
		else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < BenchtopDesignerBlockEntity.STASH_SLOTS)
			said = List.of(label("tip.stash"));
		DesignerHint.render(graphics, font, said, mouseX, mouseY);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		pockets();
		if (sure > 0)
			sure--;
		if (mode == Mode.RUN && minecraft != null && minecraft.level != null)
			run.tick(minecraft.level, designer().getBlockPos(), designer().packSize(), designer().report());
	}

	/** Whether a drag with this in the hand draws a row, rather than turning the view. */
	private boolean draws(ItemStack stack) {
		return !stack.isEmpty() && !loadable(stack) && !DesignerEditor.isWrench(stack) && !(stack.getItem() instanceof TimingToolItem);
	}

	/**
	 * The row a press of the left button would begin: from where the held block would go, or from the block it would be used
	 * on. None with nothing to lay, off the sheet, or with Alt held, when the drag turns the view.
	 */
	private @Nullable DesignerRow rowFrom(double mouseX, double mouseY) {
		DesignerEditor.Aim aim = aim(mouseX, mouseY);
		if (aim == null || !draws(held()) || links(aim) || hasAltDown())
			return null;
		DesignerPlacing placing = placing(aim);
		if (placing != null && placing.fits()) {
			BlockPos cell = placing.cell();
			return new DesignerRow(hasShiftDown() ? inCell(aim, cell) : aim, cell, mouseX, mouseY);
		}
		return view.standing(aim.cell()) == null ? null : new DesignerRow(aim, aim.cell(), mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (layers.holds(mouseX, mouseY)) {
			layers.choose(mouseY);
			keep();
			return true;
		}
		if (search.visible && menu.getCarried()
			.isEmpty() && parts.holds(mouseX, mouseY)) {
			parts.click(mouseX, mouseY);
			setFocused(null);
			return true;
		}
		if (!view.holds(mouseX, mouseY)) {
			boolean taken = super.mouseClicked(mouseX, mouseY, button);
			// A button that keeps the focus would be pressed again by the space bar; the search box wants it
			if (getFocused() != search || !search.isMouseOver(mouseX, mouseY))
				setFocused(null);
			return taken;
		}
		setFocused(null);
		// The right button while a row is being drawn gives it up
		if (row != null) {
			row = null;
			pressed = -1;
			return true;
		}
		if (mode == Mode.DYNO)
			// The pin button lies over the view
			return super.mouseClicked(mouseX, mouseY, button);
		if (mode == Mode.RUN && button == 0 && run.press(mouseX, mouseY))
			return true;
		pressed = button;
		moved = 0;
		row = button == 0 && mode == Mode.BUILD ? rowFrom(mouseX, mouseY) : null;
		return true;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (mode == Mode.RUN && run.drag(mouseX))
			return true;
		if (pressed < 0) {
			if (layers.holds(mouseX, mouseY) && held().isEmpty()) {
				layers.choose(mouseY);
				keep();
				return true;
			}
			return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
		}
		if (row != null) {
			row.to(view.camera, mouseX, mouseY);
			return true;
		}
		moved += Math.abs(dragX) + Math.abs(dragY);
		if (moved > DRAG)
			if (pressed == 1)
				view.camera.pan(dragX, dragY);
			else
				view.camera.turn(dragX, dragY);
		return true;
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (run != null)
			run.release();
		if (pressed < 0)
			return super.mouseReleased(mouseX, mouseY, button);
		if (button != pressed)
			return true;
		pressed = -1;
		DesignerRow drawn = row;
		row = null;
		if (drawn != null && drawn.length() > 1)
			PacketDistributor.sendToServer(DesignerAction.row(menu.containerId, drawn.aim, drawn.to(), turns()));
		else if (drawn != null)
			// A press that never left its cell is a click, however the mouse trembled
			click(button, drawn.aim);
		else if (moved <= DRAG && mode == Mode.BUILD)
			click(button, aim(mouseX, mouseY));
		return true;
	}

	/** A click on the view that was not a drag. */
	private void click(int button, DesignerEditor.@Nullable Aim aim) {
		if (button == 2 && designer().drafting()) {
			// More of a part is never short in a draft: pointing at a block picks its kind
			BlockState there = aim == null ? null : view.standing(aim.cell());
			if (there != null && DraftPalette.offers(there.getBlock()
				.asItem()))
				parts.choose(there.getBlock()
					.asItem());
			return;
		}
		if (button == 0 && loadable(held())) {
			send(DesignerAction.LOAD, 0);
			return;
		}
		if (aim == null)
			return;
		switch (button) {
			case 0 -> {
				if (hasShiftDown() && DesignerEditor.isWrench(held()))
					edit(DesignerEditor.Op.TAKE_BLOCK, aim, 0);
				else
					edit(DesignerEditor.Op.USE, aim, held().getItem() instanceof BlockItem ? turns() : hasShiftDown() ? 1 : 0);
			}
			case 1 -> edit(hasShiftDown() ? DesignerEditor.Op.TAKE_PART : DesignerEditor.Op.TAKE_BLOCK, aim, 0);
			case 2 -> PacketDistributor.sendToServer(DesignerAction.pick(menu.containerId, aim.cell()));
			default -> {
			}
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (search.visible && parts.holds(mouseX, mouseY)) {
			parts.scroll(scrollY);
			return true;
		}
		if (!view.holds(mouseX, mouseY) && !layers.holds(mouseX, mouseY))
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		// With shift held some systems send the wheel sideways
		double notches = scrollY != 0 ? scrollY : scrollX;
		if (mode == Mode.DYNO)
			return true;
		if (hasControlDown() && mode == Mode.BUILD)
			dial((int) Math.signum(notches) * (hasShiftDown() ? BIG_STEP : 1), aim(mouseX, mouseY));
		else if (hasShiftDown() || layers.holds(mouseX, mouseY))
			layer((int) Math.signum(notches));
		else
			view.zoom(notches, mouseX, mouseY);
		return true;
	}

	private void dial(int steps, DesignerEditor.@Nullable Aim aim) {
		List<DesignerDials.Set> dials = aim == null ? List.of() : dialsOf(aim.cell());
		if (!dials.isEmpty() && steps != 0)
			PacketDistributor.sendToServer(DesignerAction.dial(menu.containerId, aim.cell(), chosen(aim.cell(), dials.size()), steps));
	}

	private double mouseX() {
		return minecraft == null ? 0 : minecraft.mouseHandler.xpos() * width / minecraft.getWindow()
			.getScreenWidth();
	}

	private double mouseY() {
		return minecraft == null ? 0 : minecraft.mouseHandler.ypos() * height / minecraft.getWindow()
			.getScreenHeight();
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		// Typing a part's name must not close the screen or turn a block
		if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
			search.keyPressed(key, scan, modifiers);
			return true;
		}
		if (hasControlDown() && (key == GLFW.GLFW_KEY_Z || key == GLFW.GLFW_KEY_Y)) {
			send(key == GLFW.GLFW_KEY_Y || hasShiftDown() ? DesignerAction.REDO : DesignerAction.UNDO, 0);
			return true;
		}
		if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
			layer(key == GLFW.GLFW_KEY_PAGE_UP ? 1 : -1);
			return true;
		}
		if (mode == Mode.BUILD && view.holds(mouseX(), mouseY())) {
			DesignerEditor.Aim aim = aim(mouseX(), mouseY());
			switch (key) {
				case GLFW.GLFW_KEY_R -> {
					turn(aim);
					return true;
				}
				case GLFW.GLFW_KEY_F -> {
					frame();
					return true;
				}
				case GLFW.GLFW_KEY_TAB -> {
					if (aim != null && !dialsOf(aim.cell()).isEmpty())
						dial = chosen(aim.cell(), Integer.MAX_VALUE) + 1;
					return true;
				}
				default -> {
				}
			}
		}
		return super.keyPressed(key, scan, modifiers);
	}

	/** Turns the held block before it is put down, or with none in the hand the block pointed at. */
	private void turn(DesignerEditor.@Nullable Aim aim) {
		DesignerPlacing placing = placing(aim);
		if (placing == null)
			edit(DesignerEditor.Op.TURN, aim, 0);
		else
			turns = turns() + (hasShiftDown() ? -1 : 1);
	}

}
