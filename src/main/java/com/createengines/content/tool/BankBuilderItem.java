package com.createengines.content.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import com.createengines.advancement.CETriggers;
import com.createengines.content.BuildPermission;
import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.advancement.Milestone;
import com.createengines.config.CEConfig;
import com.createengines.content.camshaft.CamshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.WearService;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEItems;
import com.createengines.registry.CELang;
import com.createengines.registry.CETwoStrokeBlocks;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Lays out a bank of cylinders in one click. Using it on a crank throw sets a cylinder, its head and (from what the
 * builder has in their pockets) the piston, rod and injector on the face that was clicked, and on the same face of every
 * other throw of the crankshaft. The layout decides which faces:
 * <ul>
 *     <li><b>Inline</b>: the clicked face only.</li>
 *     <li><b>Vee</b>: two upright banks diagonal to the crank, one block out through the clicked face and one to each
 *     side of it, as in a 90 degree V.</li>
 *     <li><b>Flat</b>: the clicked face and the one opposite it, as in a boxer.</li>
 *     <li><b>W</b>: the clicked face and the two a quarter turn either side of it, three banks on one crank.</li>
 *     <li><b>X</b>: all four faces, four banks on one crank.</li>
 * </ul>
 * The layout is saved on the item as its place in {@link Layout}, so new layouts only ever go on the end.
 * Sneak-using it, in the air or on a block, changes the layout, and each time the layouts come round it changes between
 * standard and precision parts. Precision builds use precision cylinders, heads, forged pistons and precision injectors,
 * and also swap those in for the standard parts already on the throws, handing the old ones back. Parts come out of the
 * player's inventory (a creative player needs none); a spot that is already built is only filled in, and a spot that is
 * blocked, or that a claim keeps the player out of, is left alone.
 * <p>
 * A crank whose cylinders are all two-strokes, or an empty one and a builder carrying Ported Cylinders and no other, gets
 * Ported Cylinders; a precision build swaps a Ported Cylinder for the Precision Ported one, so it keeps its ports.
 * <p>
 * Two extras are laid only for a builder who is carrying them, creative or not, so a diesel stays as it should be:
 * <b>spark plugs</b> go into the heads, and <b>camshafts and cam lobes</b> make a cam line beside the bank, parallel to
 * the crank, with a lobe in reach of every cylinder: beside each block for an inline or a flat, between the banks of a vee,
 * where one lobe times both banks, and in each valley of a W or an X. The line still has to be geared to half the crank's speed and its lobes timed (the
 * Timing Tool does that). Pipes and fuel are still the builder's.
 */
public class BankBuilderItem extends Item {

	public enum Layout {
		// Saved by ordinal: append only, never reorder or remove
		INLINE, VEE, FLAT, W, X
	}

	private static final String LAYOUT_TAG = "Layout";
	private static final String PRECISION_TAG = "Precision";
	private static final Layout[] LAYOUTS = Layout.values();

	public BankBuilderItem(Properties properties) {
		super(properties);
	}

	public static Layout layout(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null)
			return Layout.INLINE;
		return LAYOUTS[Math.floorMod(data.copyTag()
			.getInt(LAYOUT_TAG), LAYOUTS.length)];
	}

	/** Whether the builder is set to precision parts. */
	public static boolean precision(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data != null && data.copyTag()
			.getBoolean(PRECISION_TAG);
	}

	private static Component gradeName(boolean precision) {
		return CELang.translate(precision ? "tool.bank_builder.grade.precision" : "tool.bank_builder.grade.standard")
			.component();
	}

	private static Component layoutName(Layout layout) {
		return CELang.translate("tool.bank_builder.layout." + layout.name()
			.toLowerCase(Locale.ROOT))
			.component();
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isShiftKeyDown())
			return InteractionResultHolder.pass(stack);
		cycle(stack, level, player);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();
		if (player == null)
			return InteractionResult.PASS;
		ItemStack stack = context.getItemInHand();
		if (player.isShiftKeyDown()) {
			cycle(stack, level, player);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!level.isClientSide) {
			RecordedBlueprint plan = BlueprintItem.recorded(player.getOffhandItem());
			if (plan != null)
				BlueprintItem.buildFor(level, context, plan, player);
			else
				build(level, context.getClickedPos(), context.getClickedFace(), layout(stack), precision(stack), player);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	private static void cycle(ItemStack stack, Level level, Player player) {
		if (level.isClientSide)
			return;
		Layout next = LAYOUTS[(layout(stack).ordinal() + 1) % LAYOUTS.length];
		// The layouts come round to inline again: that is when the grade of parts changes
		boolean grade = precision(stack) ^ next == Layout.INLINE;
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			tag.putInt(LAYOUT_TAG, next.ordinal());
			tag.putBoolean(PRECISION_TAG, grade);
		});
		player.displayClientMessage(CELang.translate("tool.bank_builder.layout", layoutName(next), gradeName(grade))
			.component(), true);
		level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f,
			1.4f);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(CELang.translate("tool.bank_builder.layout", layoutName(layout(stack)), gradeName(precision(stack)))
			.component()
			.copy()
			.withStyle(ChatFormatting.AQUA));
		tooltip.add(CELang.translate("tool.bank_builder.hint")
			.component()
			.copy()
			.withStyle(ChatFormatting.DARK_GRAY));
		tooltip.add(CELang.translate("tooltip.bank_builder.blueprint")
			.component()
			.copy()
			.withStyle(ChatFormatting.DARK_GRAY));
	}

	/**
	 * What a build did.
	 *
	 * @param throwsFound crank throws on the line
	 * @param cylinders   cylinder blocks placed
	 * @param heads       head blocks placed
	 * @param fitted      pistons, rods and injectors fitted
	 * @param blocked     places something else was in the way of, or the player may not build in
	 * @param missing     blocks that were needed and the builder did not have
	 * @param upgraded    standard parts swapped for precision ones
	 * @param camBlocks   camshaft and cam lobe blocks laid beside the bank
	 */
	public record Result(int throwsFound, int cylinders, int heads, int fitted, int blocked, int missing, int upgraded,
						 int camBlocks) {
	}

	/**
	 * Where the cam line or lines go, as offsets from a throw, for a layout built on the face {@code side}: beside the
	 * cylinder block on the side a quarter turn round the crank from the bore (the next face a vee builds on), so
	 * the lobe's axis is the crank's and does not point into the block. A vee has the one line between its banks, straight
	 * out from the throw and touching the block of both; a flat has a line by each block. A W has a line in each of its two valleys, either side of
	 * the middle bank, and an X one in each of its four.
	 */
	public static List<BlockPos> camOffsets(Layout layout, Axis axis, Direction side) {
		Direction beside = side.getClockWise(axis);
		Direction other = side.getCounterClockWise(axis);
		Direction opposite = side.getOpposite();
		return switch (layout) {
			case INLINE -> List.of(valley(side, beside));
			case VEE -> List.of(BlockPos.ZERO.relative(side));
			case FLAT -> List.of(valley(side, beside), valley(opposite, beside));
			case W -> List.of(valley(side, beside), valley(side, other));
			case X -> List.of(valley(side, beside), valley(beside, opposite), valley(opposite, other), valley(other, side));
		};
	}

	private static BlockPos valley(Direction one, Direction two) {
		return BlockPos.ZERO.relative(one)
			.relative(two);
	}

	/**
	 * Where one bank's cylinder goes: bored along {@code bore}, one block that way from the throw, and one more to
	 * {@code lean} if it stands diagonal to the throw; its head is the next block along the bore.
	 */
	public record Seat(Direction bore, @Nullable Direction lean) {
		public BlockPos cylinder(BlockPos crankThrow) {
			BlockPos straight = crankThrow.relative(bore);
			return lean == null ? straight : straight.relative(lean);
		}
	}

	/** The cylinders a layout builds on each throw, given the face that was clicked. */
	public static List<Seat> seats(Layout layout, Axis axis, Direction clicked) {
		if (layout == Layout.VEE)
			return List.of(new Seat(clicked, clicked.getClockWise(axis)), new Seat(clicked, clicked.getCounterClockWise(axis)));
		return faces(layout, axis, clicked).stream()
			.map(face -> new Seat(face, null))
			.toList();
	}

	/** The faces of a throw that the cylinders of a layout are bored away from, given the face that was clicked. */
	public static List<Direction> faces(Layout layout, Axis axis, Direction clicked) {
		List<Direction> faces = new ArrayList<>();
		faces.add(clicked);
		switch (layout) {
			// A vee's two banks are both bored the clicked way
			case INLINE, VEE -> {
			}
			case FLAT -> faces.add(clicked.getOpposite());
			case W -> {
				faces.add(clicked.getClockWise(axis));
				faces.add(clicked.getCounterClockWise(axis));
			}
			case X -> {
				faces.add(clicked.getClockWise(axis));
				faces.add(clicked.getOpposite());
				faces.add(clicked.getCounterClockWise(axis));
			}
		}
		return faces;
	}

	private static void build(Level level, BlockPos clicked, Direction face, Layout layout, boolean precision,
							  Player player) {
		BlockState state = level.getBlockState(clicked);
		if (!(state.getBlock() instanceof CrankshaftBlock)) {
			tell(player, CELang.translate("tool.bank_builder.no_crank")
				.component(), ChatFormatting.RED);
			return;
		}
		Axis axis = state.getValue(BlockStateProperties.AXIS);
		// Clicking an end of the crank has no side to build on: use the top, or the north for an upright crank
		Direction side = face.getAxis() == axis ? axis == Axis.Y ? Direction.NORTH : Direction.UP : face;
		Result result = build(level, clicked, side, layout, precision, player, player.isCreative());
		if (result.throwsFound() == 0) {
			tell(player, CELang.translate("tool.bank_builder.no_throws")
				.component(), ChatFormatting.RED);
			return;
		}
		tell(player, CELang.translate("tool.bank_builder.built", result.cylinders(), result.heads(), result.throwsFound())
			.component(), result.missing() > 0 || result.blocked() > 0 ? ChatFormatting.GOLD : ChatFormatting.GREEN);
		if (result.upgraded() > 0)
			player.displayClientMessage(CELang.translate("tool.bank_builder.upgraded", result.upgraded())
				.component()
				.copy()
				.withStyle(ChatFormatting.GRAY), false);
		if (result.camBlocks() > 0) {
			player.displayClientMessage(CELang.translate("tool.bank_builder.cams", result.camBlocks())
				.component()
				.copy()
				.withStyle(ChatFormatting.GRAY), false);
			if (player instanceof ServerPlayer server)
				CETriggers.EVENT.get()
					.trigger(server, Milestone.CAMS_LAID);
		}
		if (result.blocked() > 0)
			player.displayClientMessage(CELang.translate("tool.bank_builder.blocked", result.blocked())
				.component()
				.copy()
				.withStyle(ChatFormatting.GRAY), false);
		if (result.missing() > 0)
			player.displayClientMessage(CELang.translate("tool.bank_builder.missing", result.missing())
				.component()
				.copy()
				.withStyle(ChatFormatting.GRAY), false);
		if (result.cylinders() + result.heads() + result.upgraded() > 0) {
			level.playSound(null, clicked, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
			if (player instanceof ServerPlayer server)
				CETriggers.EVENT.get()
					.trigger(server, Milestone.BANK_BUILT);
		}
	}

	/**
	 * Builds the layout on every throw of the crank line through {@code clicked}, taking parts from the player's
	 * inventory unless {@code free}. A cylinder needs a cylinder block and a head needs a head block; the piston, rod
	 * and injector are fitted if the player has them.
	 */
	public static Result build(Level level, BlockPos clicked, Direction side, Layout layout, Player player, boolean free) {
		return build(level, clicked, side, layout, false, player, free);
	}

	/**
	 * As above, with {@code precision} parts: new cylinders and heads are the precision ones, new pistons and injectors
	 * the forged and common-rail ones, and the standard parts already on the throws are swapped for them, as far as the
	 * builder has precision parts to swap in. The standard parts come back to the builder.
	 */
	public static Result build(Level level, BlockPos clicked, Direction side, Layout layout, boolean precision,
							   Player player, boolean free) {
		Axis axis = level.getBlockState(clicked)
			.getValue(BlockStateProperties.AXIS);
		List<Seat> seats = seats(layout, axis, side);
		List<BlockPos> throwPositions = new ArrayList<>();
		int limit = CEConfig.MAX_CRANK_SEGMENTS.get();
		BlockPos start = clicked;
		for (int i = 0; i < limit && isCrank(level.getBlockState(start.relative(axis, -1)), axis); i++)
			start = start.relative(axis, -1);
		BlockPos cursor = start;
		for (int i = 0; i < limit && isCrank(level.getBlockState(cursor), axis); i++) {
			if (((CrankshaftBlock) level.getBlockState(cursor)
				.getBlock()).isThrow())
				throwPositions.add(cursor);
			cursor = cursor.relative(axis, 1);
		}

		Supplies supplies = new Supplies(player, free);
		int cylinders = 0;
		int heads = 0;
		int fitted = 0;
		int blocked = 0;
		int missing = 0;
		int[] counts = new int[2];
		boolean ported = twoStrokes(level, throwPositions, seats, supplies);
		for (BlockPos throwPos : throwPositions) {
			for (Seat seat : seats) {
				Direction bore = seat.bore();
				BlockPos cylinderPos = seat.cylinder(throwPos);
				BlockPos headPos = cylinderPos.relative(bore);

				BlockState cylinder = level.getBlockState(cylinderPos);
				if (!(cylinder.getBlock() instanceof CylinderBlock) || cylinder.getValue(CylinderBlock.FACING) != bore) {
					if (!canBuildOn(level, cylinderPos, player)) {
						blocked++;
						continue;
					}
					Block block = precision ? supplies.takeBlock(cylinderBlock(true, ported))
						: supplies.takeBlock(cylinderBlock(false, ported), cylinderBlock(true, ported));
					if (block == null) {
						missing++;
						continue;
					}
					cylinder = block.defaultBlockState()
						.setValue(CylinderBlock.FACING, bore);
					level.setBlockAndUpdate(cylinderPos, cylinder);
					cylinders++;
				} else if (!BuildPermission.mayBuild(player, level, cylinderPos)) {
					blocked++;
					continue;
				}
				// A wreck is not the builder's to clear: no part goes in and no block is swapped until a Service Kit has cleared it
				boolean wrecked = level.getBlockEntity(cylinderPos) instanceof com.createengines.content.cylinder.CylinderBlockEntity body
					&& body.showsThrown();
				if (!wrecked && precision && cylinder.getBlock() instanceof CylinderBlock existing && !existing.precision()) {
					Block better = supplies.takeBlock(cylinderBlock(true, existing.ported()));
					if (better != null) {
						BlockState swapped = better.defaultBlockState();
						for (var property : cylinder.getProperties())
							swapped = copy(cylinder, swapped, property);
						BlockSwap.keepingContents(level, cylinderPos, swapped);
						supplies.giveBack(new ItemStack(cylinderBlock(false, existing.ported())));
						cylinder = swapped;
						counts[1]++;
					}
				}
				if (!wrecked)
					fillCylinder(level, cylinderPos, cylinder, supplies, precision, counts);

				BlockState head = level.getBlockState(headPos);
				if (!(head.getBlock() instanceof CylinderHeadBlock) || head.getValue(CylinderHeadBlock.FACING) != bore) {
					if (!canBuildOn(level, headPos, player)) {
						blocked++;
						continue;
					}
					Block block = precision ? supplies.takeBlock(CEBlocks.PRECISION_CYLINDER_HEAD.get())
						: supplies.takeBlock(CEBlocks.CYLINDER_HEAD.get(), CEBlocks.PRECISION_CYLINDER_HEAD.get());
					if (block == null) {
						missing++;
						continue;
					}
					head = block.defaultBlockState()
						.setValue(CylinderHeadBlock.FACING, bore);
					level.setBlockAndUpdate(headPos, head);
					heads++;
				} else if (!BuildPermission.mayBuild(player, level, headPos)) {
					blocked++;
					continue;
				}
				boolean ruined = level.getBlockEntity(headPos) instanceof com.createengines.content.head.CylinderHeadBlockEntity top
					&& (top.showsBroken() || top.showsWarped());
				if (!ruined && precision && head.getBlock() instanceof CylinderHeadBlock existing && !existing.precision()) {
					Block better = supplies.takeBlock(CEBlocks.PRECISION_CYLINDER_HEAD.get());
					if (better != null) {
						BlockState swapped = better.defaultBlockState();
						for (var property : head.getProperties())
							swapped = copy(head, swapped, property);
						BlockSwap.keepingContents(level, headPos, swapped);
						supplies.giveBack(new ItemStack(CEBlocks.CYLINDER_HEAD.get()));
						head = swapped;
						counts[1]++;
					}
				}
				if (!head.getValue(CylinderHeadBlock.HAS_INJECTOR)) {
					ItemEntry<Item> taken = precision ? supplies.takeItem(CEItems.PRECISION_INJECTOR, CEItems.FUEL_INJECTOR)
						: supplies.takeItem(CEItems.FUEL_INJECTOR, CEItems.PRECISION_INJECTOR);
					if (taken != null) {
						head = head.setValue(CylinderHeadBlock.HAS_INJECTOR, true)
							.setValue(CylinderHeadBlock.FINE_INJECTOR, taken == CEItems.PRECISION_INJECTOR);
						level.setBlockAndUpdate(headPos, head);
						counts[0]++;
					}
				} else if (precision && !head.getValue(CylinderHeadBlock.FINE_INJECTOR)
					&& supplies.takeItem(CEItems.PRECISION_INJECTOR) != null) {
					level.setBlockAndUpdate(headPos, head.setValue(CylinderHeadBlock.FINE_INJECTOR, true));
					supplies.giveBack(CEItems.FUEL_INJECTOR.asStack());
					counts[1]++;
				}
				// A plug only if the builder is carrying one: a diesel has none. A precision build takes a plasma system first
				BlockState plugged = level.getBlockState(headPos);
				if (plugged.getBlock() instanceof CylinderHeadBlock && !plugged.getValue(CylinderHeadBlock.HAS_SPARK_PLUG)) {
					Item first = precision ? CEItems.PLASMA_INJECTION_SYSTEM.get() : CEItems.SPARK_PLUG.get();
					Item second = precision ? CEItems.SPARK_PLUG.get() : CEItems.PLASMA_INJECTION_SYSTEM.get();
					Item taken = supplies.takeExtra(first) ? first : supplies.takeExtra(second) ? second : null;
					if (taken != null) {
						level.setBlockAndUpdate(headPos, plugged.setValue(CylinderHeadBlock.HAS_SPARK_PLUG, true)
							.setValue(CylinderHeadBlock.PLASMA, taken == CEItems.PLASMA_INJECTION_SYSTEM.get()));
						counts[0]++;
					}
				}
				// A head with no gasket of its own gets the best new one the builder carries (never a worn one: a worn
				// part keeps its wear on the item, and the builder would otherwise hand back a new one)
				if (level.getBlockEntity(headPos) instanceof com.createengines.content.head.CylinderHeadBlockEntity gasketHead
					&& !gasketHead.showsBroken() && !gasketHead.hasGasketItem()) {
					for (ItemEntry<Item> gasket : new ItemEntry[] {CEItems.COPPER_GASKET, CEItems.RUBBER_GASKET,
						CEItems.CARDBOARD_GASKET, CEItems.STOCK_GASKET}) {
						if (supplies.takeExtra(gasket.get())) {
							gasketHead.fit(WearService.gasketOf(gasket.asStack()), 0);
							counts[0]++;
							break;
						}
					}
				}
			}
		}
		int[] cams = layCams(level, throwPositions, axis, camOffsets(layout, axis, side), supplies, player);
		return new Result(throwPositions.size(), cylinders, heads, fitted + counts[0], blocked + cams[1],
			missing + cams[2], counts[1], cams[0]);
	}

	private static Block cylinderBlock(boolean precision, boolean ported) {
		if (ported)
			return (precision ? CETwoStrokeBlocks.PRECISION_PORTED_CYLINDER : CETwoStrokeBlocks.PORTED_CYLINDER).get();
		return (precision ? CEBlocks.PRECISION_CYLINDER : CEBlocks.CYLINDER).get();
	}

	/** Whether this bank is to be of two-strokes: see the class. A crank that mixes the two is filled with Cylinders. */
	private static boolean twoStrokes(Level level, List<BlockPos> throwPositions, List<Seat> seats, Supplies supplies) {
		boolean found = false;
		for (BlockPos throwPos : throwPositions)
			for (Seat seat : seats)
				if (level.getBlockState(seat.cylinder(throwPos))
					.getBlock() instanceof CylinderBlock there) {
					if (!there.ported())
						return false;
					found = true;
				}
		if (found)
			return true;
		return !supplies.hasExtra(cylinderBlock(false, false).asItem())
			&& !supplies.hasExtra(cylinderBlock(true, false).asItem())
			&& (supplies.hasExtra(cylinderBlock(false, true).asItem())
				|| supplies.hasExtra(cylinderBlock(true, true).asItem()));
	}

	/**
	 * Lays the cam line for the bank, if the builder is carrying a cam lobe: a lobe at each throw's offset (see
	 * {@link #camOffsets}), and camshaft blocks in the gaps between them so the line is unbroken, all along the crank's
	 * axis. A cell that already holds a camshaft block is left, and one something else is in is blocked.
	 *
	 * @return the blocks laid at 0, the places blocked at 1 and the blocks the builder lacked at 2
	 */
	private static int[] layCams(Level level, List<BlockPos> throwPositions, Axis axis, List<BlockPos> camLines,
								 Supplies supplies, Player player) {
		int[] laid = new int[3];
		if (throwPositions.isEmpty() || !supplies.hasExtra(CEBlocks.CAM_LOBE.get()
			.asItem()))
			return laid;
		for (BlockPos offset : camLines) {
			BlockPos first = throwPositions.get(0)
				.offset(offset);
			BlockPos last = throwPositions.get(throwPositions.size() - 1)
				.offset(offset);
			int span = axis.choose(last.getX() - first.getX(), last.getY() - first.getY(), last.getZ() - first.getZ());
			for (int step = 0; step <= span; step++) {
				BlockPos cell = first.relative(axis, step);
				BlockState there = level.getBlockState(cell);
				if (there.getBlock() instanceof CamshaftBlock && there.getValue(BlockStateProperties.AXIS) == axis)
					continue;
				boolean lobe = throwPositions.contains(cell.subtract(offset));
				if (!canBuildOn(level, cell, player)) {
					laid[1]++;
					continue;
				}
				Block block = supplies.takeExtraBlock(lobe ? CEBlocks.CAM_LOBE.get() : CEBlocks.CAMSHAFT.get());
				if (block == null) {
					laid[2]++;
					continue;
				}
				level.setBlockAndUpdate(cell, block.defaultBlockState()
					.setValue(BlockStateProperties.AXIS, axis));
				laid[0]++;
			}
		}
		return laid;
	}

	/** Copies one block state property from {@code from} onto {@code to}, if {@code to} has it. */
	private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to,
															 net.minecraft.world.level.block.state.properties.Property<T> property) {
		return to.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
	}

	/**
	 * Fits a piston and a rod if the cylinder lacks them and the builder has them, and in a precision build swaps a
	 * standard piston for a forged one. {@code counts} gains the parts fitted at 0 and the parts swapped at 1.
	 */
	private static void fillCylinder(Level level, BlockPos pos, BlockState state, Supplies supplies, boolean precision,
									 int[] counts) {
		boolean changed = false;
		BlockState before = state;
		boolean swapped = false;
		if (!state.getValue(CylinderBlock.HAS_PISTON)) {
			ItemEntry<Item> taken = precision ? supplies.takeItem(CEItems.FORGED_PISTON, CEItems.PISTON)
				: supplies.takeItem(CEItems.PISTON, CEItems.FORGED_PISTON);
			if (taken != null) {
				state = state.setValue(CylinderBlock.HAS_PISTON, true)
					.setValue(CylinderBlock.FORGED_PISTON, taken == CEItems.FORGED_PISTON);
				counts[0]++;
				changed = true;
			}
		} else if (precision && !state.getValue(CylinderBlock.FORGED_PISTON)
			// A seized piston comes out only with a Service Kit
			&& !(level.getBlockEntity(pos) instanceof com.createengines.content.cylinder.CylinderBlockEntity stuck && stuck.showsSeized())
			&& supplies.takeItem(CEItems.FORGED_PISTON) != null) {
			state = state.setValue(CylinderBlock.FORGED_PISTON, true);
			// The piston that comes out is as worn as it was in the bore, like one taken out by hand
			supplies.giveBack(WearService.withWear(CEItems.PISTON.asStack(),
				level.getBlockEntity(pos) instanceof com.createengines.content.cylinder.CylinderBlockEntity worn ? worn.pistonWear() : 0));
			swapped = true;
			counts[1]++;
			changed = true;
		}
		// A standard rod first, as it always did, and otherwise whichever other rod is carried
		var rodTaken = state.getValue(CylinderBlock.HAS_ROD) ? null
			: supplies.takeItem(CEItems.CONNECTING_ROD, CEItems.HEAVY_CONNECTING_ROD, CEItems.LIGHT_CONNECTING_ROD);
		if (rodTaken != null) {
			state = state.setValue(CylinderBlock.HAS_ROD, true);
			counts[0]++;
			changed = true;
		}
		if (!changed)
			return;
		level.setBlockAndUpdate(pos, state);
		WearService.partsChanged(level, pos, before, state);
		if (rodTaken != null && level.getBlockEntity(pos) instanceof com.createengines.content.cylinder.CylinderBlockEntity body)
			body.setRodKind(rodTaken == CEItems.HEAVY_CONNECTING_ROD ? com.createengines.engine.sim.Wear.Rod.HEAVY
				: rodTaken == CEItems.LIGHT_CONNECTING_ROD ? com.createengines.engine.sim.Wear.Rod.LIGHT
				: com.createengines.engine.sim.Wear.Rod.STANDARD);
		// A piston swapped for another leaves HAS_PISTON as it was, which partsChanged cannot see
		if (swapped && level.getBlockEntity(pos) instanceof com.createengines.content.cylinder.CylinderBlockEntity body)
			body.resetPiston();
	}

	private static boolean isCrank(BlockState state, Axis axis) {
		return state.getBlock() instanceof CrankshaftBlock && state.getValue(BlockStateProperties.AXIS) == axis;
	}

	private static boolean canBuildOn(Level level, BlockPos pos, Player player) {
		return level.isInWorldBounds(pos) && level.getBlockState(pos)
			.canBeReplaced() && BuildPermission.mayBuild(player, level, pos);
	}

	private static void tell(Player player, Component message, ChatFormatting colour) {
		player.displayClientMessage(message.copy()
			.withStyle(colour), true);
	}

	/** What the builder can draw on: a creative player has everything, anyone else what is in their pockets. */
	private static final class Supplies {

		private final Player player;
		private final boolean free;

		Supplies(Player player, boolean free) {
			this.player = player;
			this.free = free;
		}

		/** Takes one of the first of {@code items} the player has, and says which; null if they have none. */
		@SafeVarargs
		private @Nullable ItemEntry<Item> takeItem(ItemEntry<Item>... items) {
			for (ItemEntry<Item> item : items) {
				if (free)
					return item;
				if (take(stack -> item.isIn(stack) && WearService.isNew(stack)))
					return item;
			}
			return null;
		}

		/** Takes one block item of the first of {@code blocks} the player has; null if they have none. */
		private @Nullable Block takeBlock(Block... blocks) {
			for (Block block : blocks) {
				if (free)
					return block;
				if (take(stack -> stack.is(block.asItem()) && WearService.isNew(stack)))
					return block;
			}
			return null;
		}

		/**
		 * Whether the player is carrying {@code item}. The extras (spark plugs, cam blocks) are only ever laid by a builder
		 * who has them, whether they are creative or not: a creative player has everything, but does not want plugs in a diesel.
		 */
		private boolean hasExtra(Item item) {
			Inventory inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++)
				if (inventory.getItem(i)
					.is(item) && WearService.wearOf(inventory.getItem(i)) <= 0)
					return true;
			return false;
		}

		/** Takes one of {@code item} if the player is carrying one; a creative player's stack is left as it was. */
		private boolean takeExtra(Item item) {
			if (!hasExtra(item))
				return false;
			return free || take(stack -> stack.is(item) && WearService.wearOf(stack) <= 0);
		}

		/** As {@link #takeExtra} for a block's item, answering with the block. */
		private @Nullable Block takeExtraBlock(Block block) {
			return takeExtra(block.asItem()) ? block : null;
		}

		/** Hands a part that was swapped out back to the player; a creative player has no use for it. */
		private void giveBack(ItemStack stack) {
			if (!free)
				player.getInventory()
					.placeItemBackInInventory(stack);
		}

		private boolean take(Predicate<ItemStack> wanted) {
			Inventory inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				ItemStack stack = inventory.getItem(i);
				if (!stack.isEmpty() && wanted.test(stack)) {
					stack.shrink(1);
					return true;
				}
			}
			return false;
		}
	}
}
