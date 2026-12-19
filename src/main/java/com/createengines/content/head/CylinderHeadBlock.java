package com.createengines.content.head;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.EngineGlow;
import com.createengines.content.NewPartRequirement;
import com.createengines.content.PartInstallation;
import com.createengines.content.WearService;
import com.createengines.content.PartInstallation.Slot;
import com.createengines.content.airflow.AirflowPort;
import com.createengines.content.airflow.Pipes;
import com.createengines.content.airflow.PortKind;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Closes the end of a cylinder ({@link #FACING} points away from it) and holds its valves, unit injector and, in a
 * spark engine, spark plug. Its other faces are where the engine is plumbed: an intake pipe or air intake on one, an
 * exhaust on another, and a cam lobe on a third unless the cam sits beside the cylinder block instead. Every head on
 * a crankshaft shares one fuel gallery, so fuel piped into any one of them runs the whole engine.
 */
public class CylinderHeadBlock extends DirectionalBlock
	implements IBE<CylinderHeadBlockEntity>, IWrenchable, AirflowPort, SpecialBlockItemRequirement {

	public static final BooleanProperty HAS_INJECTOR = BooleanProperty.create("injector");
	public static final BooleanProperty HAS_SPARK_PLUG = BooleanProperty.create("spark_plug");
	/** Set with {@link #HAS_INJECTOR} when the injector is a precision common-rail one. */
	public static final BooleanProperty FINE_INJECTOR = BooleanProperty.create("fine_injector");

	/**
	 * An electric injector assist, which only fits a head that already has an injector (the assist sits on the injector's
	 * body). The scanner counts it only with an injector too, so a head never gets the bonus without one.
	 */
	public static final BooleanProperty HAS_ASSIST = BooleanProperty.create("assist");

	/**
	 * A high-energy ignition coil, which only fits a head that already has a spark plug (the coil sits on the plug's terminal). The
	 * scanner counts it only with a plug too.
	 */
	public static final BooleanProperty HAS_COIL = BooleanProperty.create("coil");

	/**
	 * Set with {@link #HAS_SPARK_PLUG} when what is fitted there is a Plasma Injection System, the better plug. A coil does not
	 * fit on one.
	 */
	public static final BooleanProperty PLASMA = BooleanProperty.create("plasma");

	/** In install order, which is the reverse of removal: the coil and the assist come off before the plug and injector they sit on. */
	private static final Slot[] PARTS =
		{new Slot(HAS_INJECTOR, CEItems.FUEL_INJECTOR, FINE_INJECTOR, CEItems.PRECISION_INJECTOR),
			new Slot(HAS_SPARK_PLUG, CEItems.SPARK_PLUG, PLASMA, CEItems.PLASMA_INJECTION_SYSTEM),
			new Slot(HAS_ASSIST, CEItems.INJECTOR_ASSIST, HAS_INJECTOR),
			new Slot(HAS_COIL, CEItems.IGNITION_COIL, HAS_SPARK_PLUG, "needs_plug")};

	private final boolean precision;

	public CylinderHeadBlock(Properties properties) {
		this(properties, false);
	}

	/** @param precision a four-valve head: it breathes better and lights the charge sooner */
	public CylinderHeadBlock(Properties properties, boolean precision) {
		super(properties);
		this.precision = precision;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP)
			.setValue(HAS_INJECTOR, false)
			.setValue(FINE_INJECTOR, false)
			.setValue(HAS_SPARK_PLUG, false)
			.setValue(HAS_ASSIST, false)
			.setValue(HAS_COIL, false)
			.setValue(PLASMA, false)
			.setValue(BlockStateProperties.LIT, false));
	}

	/** Whether this is the precision head. */
	public boolean precision() {
		return precision;
	}

	@Override
	protected MapCodec<? extends DirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HAS_INJECTOR, FINE_INJECTOR, HAS_SPARK_PLUG, HAS_ASSIST, HAS_COIL, PLASMA, BlockStateProperties.LIT);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getClickedFace());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	/**
	 * A schematic of a fitted head costs the injector and plug as well as the block, and the gasket if one has been fitted: a gasket is block entity
	 * data and not a block state, which Create would otherwise price at nothing. A broken head's is lost with it, so it costs none. A schematic
	 * does not carry a gasket's wear as an item; the block entity data it prints does.
	 */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		ItemRequirement needed = PartInstallation.requirement(state, PARTS);
		if (blockEntity instanceof CylinderHeadBlockEntity head && head.hasGasketItem() && !head.showsBroken())
			needed = needed.union(NewPartRequirement.of(WearService.itemFor(head.gasket())));
		return needed;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit) {
		ItemInteractionResult worn = WearService.onHead(stack, level, pos, player, hand);
		if (worn != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			return worn;
		if (PartInstallation.refusesCoil(stack, level, player, state.getValue(HAS_SPARK_PLUG) && state.getValue(PLASMA)))
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		// A plug fitted keeps the wear it had on the stack
		double carried = WearService.wearOf(stack);
		ItemInteractionResult result = PartInstallation.tryInstall(stack, state, level, pos, player, PARTS);
		if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			WearService.plugChanged(level, pos, state.getValue(HAS_SPARK_PLUG), level.getBlockState(pos).getOptionalValue(HAS_SPARK_PLUG).orElse(false), carried);
		return result;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (PartInstallation.tryRemove(state, level, pos, player,
			(slot, part) -> WearService.dressPlug(level, pos, slot.property() == HAS_SPARK_PLUG, part), PARTS)) {
			// A plug taken out has left with its wear, so the head forgets it
			WearService.plugChanged(level, pos, state.getValue(HAS_SPARK_PLUG), level.getBlockState(pos).getOptionalValue(HAS_SPARK_PLUG).orElse(false), 0);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.PASS;
	}

	/** Any face but the cylinder's takes a pipe: an intake on one, an exhaust on another. */
	@Override
	public boolean acceptsPipe(BlockState state, Direction side, PortKind kind) {
		return side != state.getValue(FACING)
			.getOpposite();
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (EngineGlow.onlyGlowChanged(state, oldState))
			return;
		// Also when a wrench turns it: pipes beside its newly open faces join, as they do for a newly placed one
		if (!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING))
			Pipes.attachNeighbours(level, pos, state);
		EngineTopology.markDirty(level, pos);
	}

	/** A head a thrown rod broke, or heat warped, is scrap: breaking it gives nothing back (its injector and plug are still returned, as they are fitted parts). */
	@Override
	protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
		if (params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof CylinderHeadBlockEntity head
			&& (head.showsBroken() || head.showsWarped()))
			return java.util.List.of();
		return super.getDrops(state, params);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		// A gasket that was fitted comes out with the head when it is broken up, as worn as it was (a broken head's is lost with it)
		if (!level.isClientSide && !movedByPiston && !state.is(newState.getBlock())
			&& level.getBlockEntity(pos) instanceof CylinderHeadBlockEntity head && !head.showsBroken()) {
			ItemStack gasket = head.gasketStack();
			if (!gasket.isEmpty())
				Block.popResource(level, pos, gasket);
		}
		PartInstallation.dropParts(state, level, pos, newState, movedByPiston,
			(slot, part) -> WearService.dressPlug(level, pos, slot.property() == HAS_SPARK_PLUG, part), PARTS);
		IBE.onRemove(state, level, pos, newState);
		if (!EngineGlow.onlyGlowChanged(state, newState))
			EngineTopology.markDirty(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
								   boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		EngineTopology.fluidMoved(level, pos, neighborBlock, neighborPos);
	}

	@Override
	public Class<CylinderHeadBlockEntity> getBlockEntityClass() {
		return CylinderHeadBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CylinderHeadBlockEntity> getBlockEntityType() {
		return CEBlockEntities.CYLINDER_HEAD.get();
	}
}
