package com.createengines.content.plate;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.WallSheetJoins;
import com.createengines.content.dyno.DynoBlockEntity;
import com.createengines.engine.EngineController;
import com.createengines.engine.blueprint.PlateOutline;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CELang;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A brass plate screwed to the side of an engine. Name it on an anvil before placing it and its name is stamped on;
 * whoever places it is put down as the builder. An empty hand on the plate stamps the figures of the engine it is fixed
 * to, taken from the same measured curve the Dynamometer reads: peak torque and peak power, each with the speed it
 * comes at. A curve that is still being measured is turned away, so a plate never carries a half-finished run. Only for
 * looks and bragging: it changes nothing about the engine. A dye, water or an ink sac finishes it ({@link PlateFinish}).
 * Plates side by side on the same face join into one bigger plate, as framed blueprints do: the first part with a name or a
 * stamp, reading from the top left, shows across all of it, and a finish goes on every part.
 */
public class MakerPlateBlock extends DirectionalBlock implements IWrenchable, IBE<MakerPlateBlockEntity> {

	public static final DirectionProperty FACING = DirectionalBlock.FACING;

	/** Joined into one bigger plate with the neighbour on that side of the face ({@link WallSheetJoins}). */
	public static final BooleanProperty JOIN_DOWN = WallSheetJoins.JOIN_DOWN;
	public static final BooleanProperty JOIN_LEFT = WallSheetJoins.JOIN_LEFT;
	public static final BooleanProperty JOIN_UP = WallSheetJoins.JOIN_UP;
	public static final BooleanProperty JOIN_RIGHT = WallSheetJoins.JOIN_RIGHT;

	/** One outline per facing and set of joined sides, from {@link PlateOutline}, the same boxes the models are made of. */
	private static final VoxelShape[] SHAPES = new VoxelShape[6 * 16];

	static {
		for (Direction facing : Direction.values())
			for (int mask = 0; mask < 16; mask++) {
				float[] b = PlateOutline.outline(mask);
				SHAPES[facing.ordinal() * 16 + mask] = WallSheetJoins.turnedBox(facing, b[0], b[1], b[2], b[3], b[4], b[5]);
			}
	}

	public MakerPlateBlock(Properties properties) {
		super(properties);
		registerDefaultState(WallSheetJoins.alone(defaultBlockState().setValue(FACING, Direction.UP)));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
		return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockPos behind = pos.relative(state.getValue(FACING)
			.getOpposite());
		BlockState support = level.getBlockState(behind);
		// Engine parts are not full cubes, so any solid thing it can be screwed to will do
		return !support.isAir() && !support.canBeReplaced() && support.getFluidState()
			.isEmpty();
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
								   BlockPos neighborPos, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		if (level.isClientSide)
			return;
		if (!canSurvive(state, level, pos))
			level.destroyBlock(pos, true);
		else if (!level.getBlockTicks()
			.hasScheduledTick(pos, this))
			level.scheduleTick(pos, this, 1);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!level.isClientSide && !oldState.is(this))
			level.scheduleTick(pos, this, 1);
	}

	/** Plates join as framed blueprints do: a moment after one is placed, removed or loaded, its group settles. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		WallSheetJoins.settleGroup(level, pos, MakerPlateBlock.class);
		// A plate added to a dyed one takes its enamel and ink, so a sheet is one colour
		if (level.getBlockEntity(pos) instanceof MakerPlateBlockEntity plate)
			plate.adoptFinish();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.isClientSide || !(level.getBlockEntity(pos) instanceof MakerPlateBlockEntity plate))
			return;
		String name = stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName()
			.getString() : "";
		plate.setNameAndBuilder(name, placer == null ? "" : placer.getName()
			.getString());
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof MakerPlateBlockEntity plate))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		ItemInteractionResult result = PlateFinish.apply(stack, plate, level, pos, player);
		// A joined plate is one plate: its enamel and glow go on every part of it
		if (!level.isClientSide && result.consumesAction())
			for (MakerPlateBlockEntity other : plate.sheetPlates())
				if (other != plate)
					other.finish(plate.facePaint(), plate.rimPaint(), plate.glows());
		return result;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(pos) instanceof MakerPlateBlockEntity plate))
			return InteractionResult.PASS;
		DynoBlockEntity.Readout readout = DynoBlockEntity.readEngineAt(level, pos.relative(state.getValue(FACING)
			.getOpposite()));
		if (readout == null) {
			player.displayClientMessage(CELang.translate("plate.no_engine")
				.component(), true);
			return InteractionResult.CONSUME;
		}
		PlateFigures figures = readout.complete() ? PlateFigures.of(readout.rpm(), readout.torque()) : null;
		if (figures != null)
			figures = figures.at((float) EngineController.speedScale());
		if (figures == null) {
			player.displayClientMessage(CELang.translate(readout.complete() ? "plate.no_power" : "plate.measuring")
				.component(), true);
			return InteractionResult.CONSUME;
		}
		EngineController engine = engineBehind(level, pos, state);
		// On a joined plate the stamp goes on the part that shows it, whichever part was used
		plate.stampTarget()
			.stamp(figures, engine == null ? null : engine.asNewFigures());
		level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ANVIL_PLACE, net.minecraft.sounds.SoundSource.BLOCKS,
			0.4f, 1.6f);
		player.displayClientMessage(CELang.translate("plate.stamped", MakerPlateBlockEntity.compact(figures.peakPower()),
				figures.powerRpm())
			.component(), true);
		return InteractionResult.CONSUME;
	}

	/** The engine the plate is fixed to, or null. */
	static @Nullable EngineController engineBehind(Level level, BlockPos pos, BlockState state) {
		return DynoBlockEntity.engineAt(level, pos.relative(state.getValue(FACING)
			.getOpposite()));
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		// Only the server checks the stamp; the client is told when it goes stale
		return level.isClientSide ? null : (tickLevel, tickPos, tickState, be) -> {
			if (be instanceof MakerPlateBlockEntity plate)
				plate.serverTick();
		};
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(FACING)
			.ordinal() * 16 + WallSheetJoins.mask(state)];
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, JOIN_DOWN, JOIN_LEFT, JOIN_UP, JOIN_RIGHT);
	}

	@Override
	protected MapCodec<? extends DirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	public Class<MakerPlateBlockEntity> getBlockEntityClass() {
		return MakerPlateBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends MakerPlateBlockEntity> getBlockEntityType() {
		return CEBlockEntities.MAKER_PLATE.get();
	}
}
