package example.opposed;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Holds the cylinder's diesel. A rebuild of the engine drops its sources and asks for new ones, so anything that has to last, as
 * this does, lives here and the provider hands it to the new source.
 *
 * <p>Pipes fill it through the fluid capability with the mod's diesel. The tank counts in fractions of a mB, because one shot is a
 * few hundredths of one.
 */
public class OpposedCylinderBlockEntity extends BlockEntity implements IFluidHandler {

	private static final ResourceLocation DIESEL = ResourceLocation.fromNamespaceAndPath("create_engines", "diesel");

	private final OpposedFuel fuel = new OpposedFuel();

	public OpposedCylinderBlockEntity(BlockPos pos, BlockState state) {
		super(OpposedAddon.CYLINDER_ENTITY.get(), pos, state);
	}

	/** The tank the crank's source draws from. */
	public OpposedFuel fuel() {
		return fuel;
	}

	public void readSignal() {
		if (level != null && !level.isClientSide)
			fuel.setThrottle(1 - level.getBestNeighborSignal(worldPosition) / 15d);
	}

	/** The source draws from the tank without touching the world, so the chunk is marked for saving here. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, OpposedCylinderBlockEntity cylinder) {
		if (cylinder.fuel.takeChanged())
			cylinder.setChanged();
	}

	@Override
	public void onLoad() {
		super.onLoad();
		readSignal();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putDouble("Diesel", fuel.amount());
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		fuel.setAmount(tag.getDouble("Diesel"));
	}

	@Override
	public int getTanks() {
		return 1;
	}

	@Override
	public FluidStack getFluidInTank(int tank) {
		int mb = (int) fuel.amount();
		return mb <= 0 ? FluidStack.EMPTY : new FluidStack(BuiltInRegistries.FLUID.get(DIESEL), mb);
	}

	@Override
	public int getTankCapacity(int tank) {
		return OpposedFuel.CAPACITY;
	}

	@Override
	public boolean isFluidValid(int tank, FluidStack stack) {
		return BuiltInRegistries.FLUID.getKey(stack.getFluid())
			.equals(DIESEL);
	}

	@Override
	public int fill(FluidStack stack, FluidAction action) {
		if (!isFluidValid(0, stack))
			return 0;
		int taken = Math.max(0, Math.min(stack.getAmount(), (int) (OpposedFuel.CAPACITY - fuel.amount())));
		if (taken > 0 && action.execute()) {
			fuel.setAmount(fuel.amount() + taken);
			setChanged();
		}
		return taken;
	}

	/** Nothing comes back out: what goes into the cylinder is burned. */
	@Override
	public FluidStack drain(FluidStack stack, FluidAction action) {
		return FluidStack.EMPTY;
	}

	@Override
	public FluidStack drain(int amount, FluidAction action) {
		return FluidStack.EMPTY;
	}
}
