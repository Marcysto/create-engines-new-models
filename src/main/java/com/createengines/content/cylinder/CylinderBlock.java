package com.createengines.content.cylinder;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.CasingStyle;
import com.createengines.content.Encasing;
import com.createengines.content.NewPartRequirement;
import com.createengines.content.PartInstallation;
import com.createengines.content.PartCompression;
import com.createengines.engine.sim.CylinderSpec;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import com.createengines.content.WearService;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.engine.sim.Wear;
import com.createengines.content.PartInstallation.Slot;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEItems;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A cylinder bore. {@link #FACING} points along the bore, away from the crank throw it must sit on. It needs a piston
 * and a connecting rod installed before it does anything.
 */
public class CylinderBlock extends DirectionalBlock
	implements IBE<CylinderBlockEntity>, IWrenchable, SpecialBlockItemRequirement {

	public static final BooleanProperty HAS_PISTON = BooleanProperty.create("piston");
	public static final BooleanProperty HAS_ROD = BooleanProperty.create("connecting_rod");
	/** Set with {@link #HAS_PISTON} when the piston is a forged precision one. */
	public static final BooleanProperty FORGED_PISTON = BooleanProperty.create("forged_piston");

	/** Set with {@link #FORGED_PISTON} when the piston is a high or low compression one, which is a forged piston reshaped. */
	public static final EnumProperty<PartCompression> COMPRESSION = EnumProperty.create("compression", PartCompression.class);
	/** The rings on the piston, none to {@link CylinderSpec#MAX_RINGS}. */
	public static final IntegerProperty RINGS = IntegerProperty.create("rings", 0, CylinderSpec.MAX_RINGS);
	/** Standing diagonal to its crank, as in a V, and not straight on a face of it: see {@link CylinderSeat}. */
	public static final BooleanProperty OFFSET = BooleanProperty.create("offset");

	private static final Slot PISTON_SLOT = new Slot(HAS_PISTON, CEItems.PISTON, FORGED_PISTON, CEItems.FORGED_PISTON)
		.withCompressions(COMPRESSION, CEItems.HIGH_COMPRESSION_PISTON, CEItems.LOW_COMPRESSION_PISTON);
	private static final Slot[] PARTS = {PISTON_SLOT, new Slot(HAS_ROD, CEItems.CONNECTING_ROD)};

	/** The item the piston in {@code state} is. */
	public static ItemStack pistonStack(BlockState state) {
		return PISTON_SLOT.fitted(state);
	}

	/** {@code state} with the piston and its rings gone. */
	public static BlockState withoutPiston(BlockState state) {
		return PISTON_SLOT.emptied(state)
			.setValue(RINGS, 0);
	}

	/** Whether the stack is any piston that goes in a cylinder. */
	public static boolean isPiston(ItemStack stack) {
		return CEItems.PISTON.isIn(stack) || CEItems.FORGED_PISTON.isIn(stack) || CEItems.HIGH_COMPRESSION_PISTON.isIn(stack)
			|| CEItems.LOW_COMPRESSION_PISTON.isIn(stack);
	}

	private final boolean precision;

	public CylinderBlock(Properties properties) {
		this(properties, false);
	}

	/** @param precision a machined, liner-bored cylinder: higher compression and less wall friction */
	public CylinderBlock(Properties properties, boolean precision) {
		super(properties);
		this.precision = precision;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP)
			.setValue(HAS_PISTON, false)
			.setValue(FORGED_PISTON, false)
			.setValue(HAS_ROD, false)
			.setValue(COMPRESSION, PartCompression.STANDARD)
			.setValue(RINGS, 0)
			.setValue(OFFSET, false)
			.setValue(Encasing.ENCASED, false)
			.setValue(Encasing.STYLE, CasingStyle.PLAIN));
	}

	/** Whether this is the precision cylinder. */
	public boolean precision() {
		return precision;
	}

	@Override
	protected MapCodec<? extends DirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HAS_PISTON, FORGED_PISTON, HAS_ROD, COMPRESSION, RINGS, OFFSET, Encasing.ENCASED,
			Encasing.STYLE);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction bore = context.getClickedFace();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		// Straight on a crank wherever there is one behind it; offset where the only crank is diagonal
		boolean offset = !(level.getBlockState(pos.relative(bore.getOpposite()))
			.getBlock() instanceof CrankshaftBlock)
			&& CylinderSeat.offsetCrank(level::getBlockState, pos, bore) != null;
		return defaultBlockState().setValue(FACING, bore)
			.setValue(OFFSET, offset);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/** A schematic of a fitted cylinder costs the piston and rod as well as the block. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		ItemRequirement needed = PartInstallation.requirement(state, PARTS);
		if (blockEntity instanceof CylinderBlockEntity body && state.getValue(HAS_ROD) && body.rodKind() != Wear.Rod.STANDARD) {
			// The block, its piston, and the rod that is really in it in place of the standard one
			ItemRequirement real = PartInstallation.requirement(state.setValue(HAS_ROD, false), PARTS);
			needed = real.union(NewPartRequirement.of(WearService.itemFor(body.rodKind())));
		}
		if (state.getValue(RINGS) == 0)
			return needed;
		return needed.union(new ItemRequirement(ItemRequirement.ItemUseType.CONSUME,
			new ItemStack(CEItems.PISTON_RING.get(), state.getValue(RINGS))));
	}

	/** A piston ring used on a cylinder goes onto its piston, one at a time. */
	private ItemInteractionResult fitRing(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
		String refusal = !state.getValue(HAS_PISTON) ? "needs_piston"
			: state.getValue(RINGS) >= CylinderSpec.MAX_RINGS ? "rings_full" : null;
		if (!level.isClientSide) {
			if (refusal != null)
				player.displayClientMessage(Component.translatable("create_engines.part." + refusal), true);
			else {
				level.setBlockAndUpdate(pos, state.setValue(RINGS, state.getValue(RINGS) + 1));
				if (!player.isCreative())
					stack.shrink(1);
				level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.4f, 1.8f);
			}
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * Sneaking with an empty hand takes the rings off one at a time, after the rod and before the piston they are on.
	 * Returns whether a ring came off.
	 */
	private static boolean removeRing(BlockState state, Level level, BlockPos pos, Player player) {
		if (!player.isShiftKeyDown() || state.getValue(HAS_ROD) || state.getValue(RINGS) == 0)
			return false;
		if (!level.isClientSide) {
			level.setBlockAndUpdate(pos, state.setValue(RINGS, state.getValue(RINGS) - 1));
			if (!player.isCreative())
				player.getInventory()
					.placeItemBackInInventory(CEItems.PISTON_RING.asStack());
			level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 0.4f, 1.8f);
		}
		return true;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit) {
		ItemInteractionResult cased = Encasing.encase(stack, state, level, pos, player);
		if (cased != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			return cased;
		// Nothing goes in or out of a cylinder that is clad
		if (state.getValue(Encasing.ENCASED))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		ItemInteractionResult serviced = WearService.onCylinder(stack, level, pos, player, hand);
		if (serviced != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			return serviced;
		if (CEItems.PISTON_RING.isIn(stack))
			return fitRing(stack, state, level, pos, player);
		// A part fitted keeps the wear it had on the stack (a new one has none)
		double carried = WearService.wearOf(stack);
		Wear.Rod rod = WearService.rodOf(stack);
		// The light and heavy rods go in where a standard one would, and the cylinder remembers which it holds
		if (rod != null && rod != Wear.Rod.STANDARD && !state.getValue(HAS_ROD)) {
			if (!level.isClientSide) {
				BlockState next = state.setValue(HAS_ROD, true);
				level.setBlockAndUpdate(pos, next);
				WearService.partsChanged(level, pos, state, next, carried);
				if (level.getBlockEntity(pos) instanceof CylinderBlockEntity body)
					body.setRodKind(rod);
				if (!player.isCreative())
					stack.shrink(1);
				level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.6f, 1.4f);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		ItemInteractionResult result = PartInstallation.tryInstall(stack, state, level, pos, player, PARTS);
		if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			WearService.partsChanged(level, pos, state, level.getBlockState(pos), carried);
		return result;
	}

	/** A wrench takes the casing off a clad cylinder before it does anything else. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		InteractionResult result = Encasing.uncase(state, context);
		return result != null ? result : IWrenchable.super.onWrenched(state, context);
	}

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		InteractionResult result = Encasing.uncase(state, context);
		return result != null ? result : IWrenchable.super.onSneakWrenched(state, context);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (!state.getValue(Encasing.ENCASED) && removeRing(state, level, pos, player))
			return InteractionResult.sidedSuccess(level.isClientSide);
		if (!state.getValue(Encasing.ENCASED) && PartInstallation.tryRemove(state, level, pos, player,
			(slot, part) -> WearService.dress(level, pos, slot, part), PARTS)) {
			WearService.partsChanged(level, pos, state, level.getBlockState(pos));
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		Encasing.dropOnRemove(state, level, pos, newState, movedByPiston);
		PartInstallation.dropParts(state, level, pos, newState, movedByPiston, (slot, part) -> WearService.dress(level, pos, slot, part),
			PARTS);
		if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock()) && state.getValue(RINGS) > 0)
			Block.popResource(level, pos, new ItemStack(CEItems.PISTON_RING.get(), state.getValue(RINGS)));
		IBE.onRemove(state, level, pos, newState);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
								   boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		EngineTopology.fluidMoved(level, pos, neighborBlock, neighborPos);
	}

	@Override
	public Class<CylinderBlockEntity> getBlockEntityClass() {
		return CylinderBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CylinderBlockEntity> getBlockEntityType() {
		return CEBlockEntities.CYLINDER.get();
	}
}
