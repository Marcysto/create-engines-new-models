package example.opposed;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.createengines.api.EngineBuild;
import com.createengines.api.EngineSourceProvider;
import com.createengines.engine.sim.TorqueSource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Finds an engine's Opposed Cylinders: each one with a crank throw at both ends of its bore. The two throws are on two different
 * crankshafts, which are one engine because Create's gearing holds them to one speed (the mod's coupled cranks), so the provider
 * sees both lines in {@link EngineBuild#segments()}.
 *
 * <p>The cylinders share the turn out evenly, so two fire half a turn apart and three a third of one.
 */
public class OpposedPistonProvider implements EngineSourceProvider {

	private static final ResourceLocation CRANK_THROW = ResourceLocation.fromNamespaceAndPath("create_engines", "crank_throw");

	@Override
	public List<TorqueSource> sourcesFor(Level level, EngineBuild build) {
		List<OpposedCylinderBlockEntity> cylinders = cylinders(level, build);
		List<TorqueSource> sources = new ArrayList<>();
		// A new source each time, holding the control that stays with the block
		for (int i = 0; i < cylinders.size(); i++)
			sources.add(new OpposedPistonSource(cylinders.get(i)
				.control(), cylinders.get(i)
					.getBlockPos(), i * 360d / cylinders.size()));
		return sources;
	}

	/** In order of position, so a rebuild hands each cylinder the same place in the turn. */
	private static List<OpposedCylinderBlockEntity> cylinders(Level level, EngineBuild build) {
		Set<BlockPos> segments = Set.copyOf(build.segments());
		Set<BlockPos> found = new TreeSet<>(Comparator.<BlockPos>comparingInt(pos -> pos.getX())
			.thenComparingInt(pos -> pos.getY())
			.thenComparingInt(pos -> pos.getZ()));
		for (BlockPos segment : build.segments()) {
			if (!isThrow(level, segment))
				continue;
			for (Direction side : Direction.values()) {
				BlockPos between = segment.relative(side);
				BlockPos beyond = segment.relative(side, 2);
				BlockState state = level.getBlockState(between);
				if (side.getAxis() != build.axis() && state.is(OpposedAddon.CYLINDER.get())
					&& state.getValue(OpposedCylinderBlock.AXIS) == side.getAxis()
					&& segments.contains(beyond) && isThrow(level, beyond))
					found.add(between.immutable());
			}
		}
		List<OpposedCylinderBlockEntity> cylinders = new ArrayList<>();
		for (BlockPos pos : found)
			if (level.getBlockEntity(pos) instanceof OpposedCylinderBlockEntity cylinder)
				cylinders.add(cylinder);
		return cylinders;
	}

	private static boolean isThrow(Level level, BlockPos pos) {
		return BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos)
			.getBlock())
			.equals(CRANK_THROW);
	}

	/** Each cylinder burns from its own tank: the engine hands its source a feed on that block's fluid handler (API 1.5). */
	@Override
	public BlockPos fuelAt(TorqueSource source) {
		return source instanceof OpposedPistonSource opposed ? opposed.cylinder() : null;
	}

	/** Placing or breaking a cylinder beside a crank has the engine ask again. */
	@Override
	public boolean watches(BlockState state) {
		return state.is(OpposedAddon.CYLINDER.get());
	}

	/** A cylinder sits beside a throw. */
	@Override
	public int reach() {
		return 1;
	}
}
