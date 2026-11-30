package com.createengines.content.camshaft;

import com.createengines.content.CasingStyle;
import com.createengines.content.Encasing;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import com.createengines.registry.CELang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Plain camshaft: an ordinary kinetic shaft as far as Create is concerned. A line of camshaft and
 * {@link CamLobeBlock cam lobe} blocks is one camshaft; it must be geared to turn at half crank speed.
 * A redstone signal on any block of the line closes the fuel rack (15 cuts fuel entirely).
 */
public class CamshaftBlock extends RotatedPillarKineticBlock implements IBE<CamshaftBlockEntity> {

	public CamshaftBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(Encasing.ENCASED, false)
			.setValue(Encasing.WINDOWED, false)
			.setValue(Encasing.STYLE, CasingStyle.PLAIN));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(Encasing.ENCASED, Encasing.WINDOWED, Encasing.STYLE);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit) {
		ItemInteractionResult result = Encasing.encase(stack, state, level, pos, player);
		return result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
			? super.useItemOn(stack, state, level, pos, player, hand, hit) : result;
	}

	/** A wrench takes the casing off a cased part before it does anything else. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		InteractionResult result = Encasing.uncase(state, context);
		return result != null ? result : super.onWrenched(state, context);
	}

	/** Sneaking with the wrench takes the casing off too, instead of breaking the part inside it. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		InteractionResult result = Encasing.uncase(state, context);
		return result != null ? result : super.onSneakWrenched(state, context);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(CELang.translate("tooltip.camshaft.fuel_cut")
			.style(ChatFormatting.GRAY)
			.component());
	}

	public boolean isLobe() {
		return false;
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return Encasing.renderShape(state);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Encasing.shape(state, AllShapes.SIX_VOXEL_POLE.get(state.getValue(AXIS)));
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		Encasing.dropOnRemove(state, level, pos, newState, isMoving);
		super.onRemove(state, level, pos, newState, isMoving);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	public Class<CamshaftBlockEntity> getBlockEntityClass() {
		return CamshaftBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CamshaftBlockEntity> getBlockEntityType() {
		return CEBlockEntities.CAMSHAFT.get();
	}
}
