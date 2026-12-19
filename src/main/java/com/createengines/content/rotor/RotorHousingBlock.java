package com.createengines.content.rotor;

import com.createengines.content.EngineGlow;
import com.createengines.content.PartInstallation;
import com.createengines.content.PartInstallation.Slot;
import com.createengines.content.airflow.AirflowPort;
import com.createengines.content.airflow.Pipes;
import com.createengines.content.airflow.PortKind;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEItems;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import com.createengines.content.PartCompression;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Wankel rotor housing. It is a link of the crankshaft line, like a throw: the eccentric journal is inside it and
 * its angle is set the same way. But it is also its own cylinder and its own head. The rotor turns inside it at a third
 * of the shaft's speed, and its three faces make three chambers that each go round the four strokes, so it fires once
 * per turn of the shaft, as often as a pair of pistons.
 * <p>
 * There are no valves and no camshaft: the intake and exhaust are ports cut in the housing wall, which the rotor opens
 * and shuts as it sweeps by. Plumb it like a head, with an intake pipe on one side and an exhaust on another. Fuel goes
 * in on any side and is shared along the crankshaft like a head's. The charge is too thin to light itself, so it takes a
 * spark plug, and the plug takes an ignition coil as a head's does.
 */
public class RotorHousingBlock extends CrankshaftBlock implements AirflowPort, SpecialBlockItemRequirement {

	public static final BooleanProperty HAS_ROTOR = BooleanProperty.create("rotor");
	public static final BooleanProperty HAS_INJECTOR = BooleanProperty.create("injector");
	/** Set with {@link #HAS_INJECTOR} when the injector is a precision common-rail one. */
	public static final BooleanProperty FINE_INJECTOR = BooleanProperty.create("fine_injector");
	public static final BooleanProperty HAS_SPARK_PLUG = BooleanProperty.create("spark_plug");
	/** The high-energy coil of a head's plug (see {@code CylinderHeadBlock.HAS_COIL}): it only fits a housing that has a plug. */
	public static final BooleanProperty HAS_COIL = BooleanProperty.create("coil");

	/** Set with {@link #HAS_ROTOR} when the rotor is a high or low compression one. */
	public static final EnumProperty<PartCompression> COMPRESSION = EnumProperty.create("compression", PartCompression.class);

	/** Set with {@link #HAS_ROTOR} when the rotor is a lightweight or precision one. */
	public static final EnumProperty<RotorMake> MAKE = EnumProperty.create("make", RotorMake.class);

	/** Faces on a rotor: each makes a chamber. */
	public static final int CHAMBERS = 3;

	/**
	 * The electric assist on the injector (see {@code CylinderHeadBlock.HAS_ASSIST}) only fits a housing that has an injector. It is
	 * not a block state property, which would double the housing's states and its memory: the block entity holds it
	 * ({@link RotorHousingBlockEntity#hasAssist()}), and this block fits, removes, drops and prices it by hand, between the injector
	 * and the plug in the order of parts.
	 */
	private static boolean fitsAssist(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
		if (!CEItems.INJECTOR_ASSIST.isIn(stack) || !(level.getBlockEntity(pos) instanceof RotorHousingBlockEntity housing)
			|| housing.hasAssist())
			return false;
		if (!state.getValue(HAS_INJECTOR)) {
			// Say why it will not go in, instead of leaving the click to do nothing
			if (!level.isClientSide)
				player.displayClientMessage(net.minecraft.network.chat.Component.translatable("create_engines.part.needs_injector"), true);
			return true;
		}
		if (!level.isClientSide) {
			housing.setAssist(true);
			if (!player.isCreative())
				stack.shrink(1);
			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE,
				net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.4f);
		}
		return true;
	}

	/**
	 * A Plasma Injection System takes the plug's place. As with the assist, which of the two is in is block entity data and not a
	 * state property ({@link RotorHousingBlockEntity#hasPlasma()}); {@link #HAS_SPARK_PLUG} is set for either.
	 */
	private static boolean fitsPlasma(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
		if (!CEItems.PLASMA_INJECTION_SYSTEM.isIn(stack) || state.getValue(HAS_SPARK_PLUG)
			|| !(level.getBlockEntity(pos) instanceof RotorHousingBlockEntity housing))
			return false;
		if (!level.isClientSide) {
			housing.setPlasma(true);
			level.setBlockAndUpdate(pos, state.setValue(HAS_SPARK_PLUG, true));
			if (!player.isCreative())
				stack.shrink(1);
			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE,
				net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.4f);
		}
		return true;
	}

	private static final Slot[] PARTS = {new Slot(HAS_ROTOR, CEItems.ROTOR)
			.withCompressions(COMPRESSION, CEItems.HIGH_COMPRESSION_ROTOR, CEItems.LOW_COMPRESSION_ROTOR)
			.withMakes(MAKE, CEItems.LIGHTWEIGHT_ROTOR, CEItems.PRECISION_ROTOR),
		new Slot(HAS_INJECTOR, CEItems.FUEL_INJECTOR, FINE_INJECTOR, CEItems.PRECISION_INJECTOR),
		new Slot(HAS_SPARK_PLUG, CEItems.SPARK_PLUG),
		new Slot(HAS_COIL, CEItems.IGNITION_COIL, HAS_SPARK_PLUG, "needs_plug")};

	public RotorHousingBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HAS_ROTOR, false)
			.setValue(HAS_INJECTOR, false)
			.setValue(FINE_INJECTOR, false)
			.setValue(HAS_SPARK_PLUG, false)
			.setValue(HAS_COIL, false)
			.setValue(COMPRESSION, PartCompression.STANDARD)
			.setValue(MAKE, RotorMake.STANDARD)
			.setValue(BlockStateProperties.LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HAS_ROTOR, HAS_INJECTOR, FINE_INJECTOR, HAS_SPARK_PLUG, HAS_COIL, COMPRESSION, MAKE, BlockStateProperties.LIT);
	}

	/** A housing is an eccentric journal with a rotor on it: it has an angle, like a throw. */
	@Override
	public boolean isThrow() {
		return true;
	}

	/** The casing is an ordinary block model; the eccentric and the rotor inside it are drawn by the visual. */
	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.block();
	}

	/** Any side face takes a pipe; the faces on the shaft's axis are where the crankshaft goes. */
	@Override
	public boolean acceptsPipe(BlockState state, Direction side, PortKind kind) {
		return side.getAxis() != state.getValue(BlockStateProperties.AXIS);
	}

	/** A schematic of a fitted housing costs the rotor, injector, plug and coil as well as the block. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		boolean plasma = state.getValue(HAS_SPARK_PLUG) && blockEntity instanceof RotorHousingBlockEntity fitted && fitted.hasPlasma();
		ItemRequirement needed = PartInstallation.requirement(plasma ? state.setValue(HAS_SPARK_PLUG, false) : state, PARTS);
		if (plasma)
			needed = needed.union(com.createengines.content.NewPartRequirement.of(CEItems.PLASMA_INJECTION_SYSTEM.asStack()));
		return blockEntity instanceof RotorHousingBlockEntity housing && housing.hasAssist()
			? needed.union(com.createengines.content.NewPartRequirement.of(CEItems.INJECTOR_ASSIST.asStack())) : needed;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit) {
		ItemInteractionResult worn = com.createengines.content.WearService.onRotor(stack, level, pos, player, hand);
		if (worn != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			return worn;
		double carried = com.createengines.content.WearService.wearOf(stack);
		if (fitsAssist(stack, state, level, pos, player)
			|| PartInstallation.refusesCoil(stack, level, player, state.getValue(HAS_SPARK_PLUG)
				&& level.getBlockEntity(pos) instanceof RotorHousingBlockEntity plasmaHousing && plasmaHousing.hasPlasma()))
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		// A plain plug going in is no plasma system, whatever the housing last held
		if (!level.isClientSide && !state.getValue(HAS_SPARK_PLUG) && CEItems.SPARK_PLUG.isIn(stack)
			&& level.getBlockEntity(pos) instanceof RotorHousingBlockEntity plain)
			plain.setPlasma(false);
		ItemInteractionResult result = fitsPlasma(stack, state, level, pos, player) ? ItemInteractionResult.sidedSuccess(level.isClientSide)
			: PartInstallation.tryInstall(stack, state, level, pos, player, PARTS);
		if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
			com.createengines.content.WearService.plugChanged(level, pos, state.getValue(HAS_SPARK_PLUG),
				level.getBlockState(pos).getOptionalValue(HAS_SPARK_PLUG).orElse(false), carried);
		return result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
			? super.useItemOn(stack, state, level, pos, player, hand, hit) : result;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		// Parts come off in the reverse of install order: the coil and plug, then the assist, then the injector
		if (player.isShiftKeyDown() && !state.getValue(HAS_SPARK_PLUG) && level.getBlockEntity(pos) instanceof RotorHousingBlockEntity housing
			&& housing.hasAssist()) {
			if (!level.isClientSide) {
				housing.setAssist(false);
				if (!player.isCreative())
					player.getInventory()
						.placeItemBackInInventory(CEItems.INJECTOR_ASSIST.asStack());
				level.playSound(null, pos, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_BREAK,
					net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.4f);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (PartInstallation.tryRemove(state, level, pos, player, (slot, part) -> com.createengines.content.WearService
			.dressPlug(level, pos, slot.property() == HAS_SPARK_PLUG, part), PARTS)) {
			if (!level.isClientSide && !level.getBlockState(pos).getOptionalValue(HAS_SPARK_PLUG).orElse(false)
				&& level.getBlockEntity(pos) instanceof RotorHousingBlockEntity emptied)
				emptied.setPlasma(false);
			// A plug taken out has left with its wear, so the housing forgets it
			com.createengines.content.WearService.plugChanged(level, pos, state.getValue(HAS_SPARK_PLUG),
				level.getBlockState(pos).getOptionalValue(HAS_SPARK_PLUG).orElse(false), 0);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return super.useWithoutItem(state, level, pos, player, hit);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
		if (EngineGlow.onlyGlowChanged(state, oldState))
			return;
		super.onPlace(state, level, pos, oldState, isMoving);
		// Also when a wrench turns it: pipes beside its newly open faces join, as they do for a newly placed one
		if (!oldState.is(this) || oldState.getValue(BlockStateProperties.AXIS) != state.getValue(BlockStateProperties.AXIS))
			Pipes.attachNeighbours(level, pos, state);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
								boolean isMoving) {
		super.neighborChanged(state, level, pos, block, fromPos, isMoving);
		// The housing is its own cylinder and head, and water against it drowns it
		EngineTopology.fluidMoved(level, pos, block, fromPos);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (EngineGlow.onlyGlowChanged(state, newState))
			return;
		if (!level.isClientSide && !isMoving && !state.is(newState.getBlock())
			&& level.getBlockEntity(pos) instanceof RotorHousingBlockEntity housing && housing.hasAssist())
			Block.popResource(level, pos, CEItems.INJECTOR_ASSIST.asStack());
		PartInstallation.dropParts(state, level, pos, newState, isMoving, (slot, part) -> com.createengines.content.WearService
			.dressPlug(level, pos, slot.property() == HAS_SPARK_PLUG, part), PARTS);
		super.onRemove(state, level, pos, newState, isMoving);
	}

	/** The block entity is a crankshaft's, so {@link #getBlockEntityClass()} stays the crankshaft's class. */
	@Override
	public BlockEntityType<? extends RotorHousingBlockEntity> getBlockEntityType() {
		return CEBlockEntities.ROTOR_HOUSING.get();
	}
}
