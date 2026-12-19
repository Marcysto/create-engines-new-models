package example.opposed;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Holds the cylinder's diesel in a fluid tank, which pipes fill through the fluid capability. The engine draws on the tank itself, through
 * the feed it gives the source because the provider named this block with {@code fuelAt} (API 1.5), so the tank lives here and the
 * source never touches it. A rebuild of the engine drops its sources and asks for new ones; this block entity stays.
 */
public class OpposedCylinderBlockEntity extends BlockEntity {

	private static final ResourceLocation DIESEL = ResourceLocation.fromNamespaceAndPath("create_engines", "diesel");

	private final OpposedControl control = new OpposedControl();
	private final FluidTank tank = new FluidTank(OpposedControl.CAPACITY,
		stack -> BuiltInRegistries.FLUID.getKey(stack.getFluid())
			.equals(DIESEL)) {
		@Override
		protected void onContentsChanged() {
			setChanged();
		}
	};

	public OpposedCylinderBlockEntity(BlockPos pos, BlockState state) {
		super(OpposedAddon.CYLINDER_ENTITY.get(), pos, state);
	}

	/** What the source reads: the throttle and, for the goggles, how much is in the tank. */
	public OpposedControl control() {
		return control;
	}

	/** The tank the fluid capability shows, and the engine's feed drains. */
	public IFluidHandler tank() {
		return tank;
	}

	public void readSignal() {
		if (level != null && !level.isClientSide)
			control.setThrottle(1 - level.getBestNeighborSignal(worldPosition) / 15d);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, OpposedCylinderBlockEntity cylinder) {
		cylinder.control.setStored(cylinder.tank.getFluidAmount());
	}

	@Override
	public void onLoad() {
		super.onLoad();
		readSignal();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tank.writeToNBT(registries, tag);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		tank.readFromNBT(registries, tag);
		control.setStored(tank.getFluidAmount());
	}
}
