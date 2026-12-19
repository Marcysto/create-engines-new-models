package com.createengines.content.crankshaft;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.Encasing;
import com.createengines.content.PartInstallation;
import com.createengines.content.PartInstallation.Slot;
import com.createengines.content.PartShapes;
import com.createengines.engine.sim.CrankType;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A crank pin offset from the axis. Cylinders mount on its four sides; its throw angle (set with a value box) and
 * the side a cylinder sits on decide when that cylinder's piston reaches top dead centre.
 */
public class CrankThrowBlock extends CrankshaftBlock implements SpecialBlockItemRequirement {

	/**
	 * Set while a Split Pin is fitted: the throw has two pins, set round from each other by its split angle, and the two rods
	 * of a V on it ride one each (see {@link SplitPins}).
	 */
	public static final BooleanProperty SPLIT_PIN = BooleanProperty.create("split_pin");
	private static final Slot[] PARTS = {new Slot(SPLIT_PIN, CEItems.SPLIT_PIN)};

	private static final VoxelShape[] SHAPES = shapes();

	/** The shaft through the whole block and the web, as wide as the web swings. */
	private static VoxelShape[] shapes() {
		VoxelShape[] shapes = new VoxelShape[3];
		for (Axis axis : Axis.values())
			shapes[axis.ordinal()] = Shapes.or(AllShapes.EIGHT_VOXEL_POLE.get(axis), PartShapes.CRANK_THROW[axis.ordinal()]);
		return shapes;
	}

	private final CrankType type;

	public CrankThrowBlock(Properties properties) {
		this(properties, CrankType.STANDARD);
	}

	public CrankThrowBlock(Properties properties, CrankType type) {
		super(properties);
		this.type = type;
		registerDefaultState(defaultBlockState().setValue(SPLIT_PIN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(SPLIT_PIN);
	}

	/** A split pin goes on by hand, as a part goes into a cylinder; a clad throw takes nothing. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (!state.getValue(Encasing.ENCASED)) {
			ItemInteractionResult result = PartInstallation.tryInstall(stack, state, level, pos, player, PARTS);
			if (result != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION)
				return result;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	/** Sneaking with an empty hand takes the pin off again. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!state.getValue(Encasing.ENCASED) && PartInstallation.tryRemove(state, level, pos, player, PARTS))
			return InteractionResult.sidedSuccess(level.isClientSide);
		return super.useWithoutItem(state, level, pos, player, hit);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		PartInstallation.dropParts(state, level, pos, newState, isMoving, PARTS);
		super.onRemove(state, level, pos, newState, isMoving);
	}

	/** A schematic of a throw with a pin costs the pin as well as the block. */
	@Override
	public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
		return PartInstallation.requirement(state, PARTS);
	}

	@Override
	public CrankType crankType() {
		return type;
	}

	@Override
	public boolean isThrow() {
		return true;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Encasing.shape(state, SHAPES[state.getValue(AXIS)
			.ordinal()]);
	}
}
