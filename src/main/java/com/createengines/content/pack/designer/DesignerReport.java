package com.createengines.content.pack.designer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackRules;
import com.createengines.content.pack.PackSize;
import com.createengines.engine.sim.PlateFigures;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * What the designer says of what stands on it (benchtop designer, docs/ROADMAP-3.0.md, stage 2): the verdict of the real scanner
 * ({@link PackRules}), the blocks at fault, and, for a design that would pack, how big its casing is and what it makes at the
 * designer's size. Worked out on the server and sent to the screen.
 *
 * @param empty     nothing stands on the designer
 * @param reason    why it would not pack, or {@link PackRules.Reason#NONE}
 * @param offenders the cells of the blocks at fault
 * @param cylinders cylinders (or rotor chambers) of the engine found, 0 with none
 * @param faults    what is wrong with any of them, as {@code CylinderFault} bits: a cylinder with no head, no injector and so on
 * @param faulty    the cells of the cylinders at fault
 * @param faultsAt  the faults of each cylinder of {@code faulty}, in its order
 * @param cells     cells the packed engine would stand in, 0 when it would not pack; -1 when it is too big to pack
 * @param shaft     the face of the build its output shaft leaves through, or null with none: such a pack turns nothing
 * @param fuelled   whether a head, rotor housing or a tank piped to the engine holds fuel: with none there is nothing to rate
 * @param measured  the engine has been run and its curve taken
 * @param figures   peak torque and power at the designer's size; null until measured, and for an engine that makes none
 * @param fuel      fuel burnt at full load at the speed of peak power, mB a minute; 0 with no figures
 * @param gaps      the different gaps between one firing and the next, degrees of the crank, shortest first: one of them for an
 *                  engine that fires evenly, none until measured and for a single cylinder
 * @param runs      the whole curve and what heat leaves of it at each size, in the order of the sizes; none until run
 */
public record DesignerReport(boolean empty, PackRules.Reason reason, List<BlockPos> offenders, int cylinders, int faults,
	List<BlockPos> faulty, List<Integer> faultsAt, int cells, @Nullable Direction shaft, boolean fuelled, boolean measured,
	@Nullable PlateFigures figures, float fuel, List<Integer> gaps, List<DesignerRun> runs) {

	/** Most offending blocks the report names. */
	public static final int MAX_OFFENDERS = 64;

	public static final DesignerReport EMPTY = new DesignerReport(true, PackRules.Reason.NONE, List.of(), 0, 0, List.of(), List.of(), 0,
		null, false, false, null, 0, List.of(), List.of());

	/** Whether the designer would pack this. */
	public boolean packs() {
		return !empty && reason == PackRules.Reason.NONE && cells > 0;
	}

	public DesignerReport withFigures(@Nullable PlateFigures taken, float burnt) {
		return new DesignerReport(empty, reason, offenders, cylinders, faults, faulty, faultsAt, cells, shaft, fuelled, true, taken,
			taken == null ? 0 : burnt, gaps, runs);
	}

	/** The same, with the sizes run so far. */
	public DesignerReport withRuns(List<DesignerRun> run) {
		return new DesignerReport(empty, reason, offenders, cylinders, faults, faulty, faultsAt, cells, shaft, fuelled, measured, figures,
			fuel, gaps, List.copyOf(run));
	}

	/** The run at a size, {@link DesignerRun#NONE} until there is one. */
	public DesignerRun run(int size) {
		return size < 0 || size >= runs.size() ? DesignerRun.NONE : runs.get(size);
	}

	/** Most gaps the report names: more than this many different ones only say that the firing is uneven. */
	private static final int MOST_GAPS = 6;
	/** Gaps closer together than this, degrees, are one: the Timing Tool counts an engine as even within half of it. */
	private static final float SAME_GAP = 1;

	/** The same, with how the engine fired as it was measured: {@code intervals} between one firing and the next, degrees. */
	public DesignerReport withFirings(float[] intervals) {
		float[] sorted = intervals.clone();
		Arrays.sort(sorted);
		List<Integer> different = new ArrayList<>();
		float last = Float.NEGATIVE_INFINITY;
		for (float gap : sorted)
			if (gap - last >= SAME_GAP && different.size() < MOST_GAPS) {
				different.add(Math.round(gap));
				last = gap;
			}
		return new DesignerReport(empty, reason, offenders, cylinders, faults, faulty, faultsAt, cells, shaft, fuelled, measured, figures,
			fuel, List.copyOf(different), runs);
	}

	/** What is wrong with the cylinder in {@code cell}, as {@code CylinderFault} bits; 0 for a sound one and for anything else. */
	public int faultsIn(BlockPos cell) {
		int at = faulty.indexOf(cell);
		return at < 0 || at >= faultsAt.size() ? 0 : faultsAt.get(at);
	}

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("empty", empty);
		tag.putString("reason", reason.name());
		tag.putLongArray("offenders", longs(offenders));
		tag.putInt("cylinders", cylinders);
		tag.putInt("faults", faults);
		tag.putLongArray("faulty", longs(faulty));
		tag.putIntArray("faults_at", faultsAt);
		tag.putInt("cells", cells);
		if (shaft != null)
			tag.putString("shaft", shaft.getName());
		tag.putBoolean("fuelled", fuelled);
		tag.putBoolean("measured", measured);
		if (figures != null) {
			tag.putFloat("torque", figures.peakTorque());
			tag.putInt("torque_rpm", figures.torqueRpm());
			tag.putFloat("power", figures.peakPower());
			tag.putInt("power_rpm", figures.powerRpm());
			tag.putFloat("fuel", fuel);
		}
		tag.putIntArray("gaps", gaps);
		ListTag sizes = new ListTag();
		for (DesignerRun run : runs)
			sizes.add(run.save());
		tag.put("runs", sizes);
		return tag;
	}

	private static long[] longs(List<BlockPos> cells) {
		return cells.stream()
			.mapToLong(BlockPos::asLong)
			.toArray();
	}

	private static List<BlockPos> cells(long[] packed) {
		List<BlockPos> cells = new ArrayList<>();
		for (long cell : packed)
			if (cells.size() < MAX_OFFENDERS)
				cells.add(BlockPos.of(cell));
		return cells;
	}

	/** Reads what {@link #save} wrote; a reason this build does not know reads as no engine. */
	public static DesignerReport load(CompoundTag tag) {
		if (!tag.contains("reason"))
			return EMPTY;
		PackRules.Reason reason = PackRules.Reason.NO_ENGINE;
		for (PackRules.Reason each : PackRules.Reason.values())
			if (each.name()
				.equals(tag.getString("reason")))
				reason = each;
		PlateFigures figures = tag.contains("torque")
			? new PlateFigures(tag.getFloat("torque"), tag.getInt("torque_rpm"), tag.getFloat("power"), tag.getInt("power_rpm"))
			: null;
		return new DesignerReport(tag.getBoolean("empty"), reason, cells(tag.getLongArray("offenders")), tag.getInt("cylinders"),
			tag.getInt("faults"), cells(tag.getLongArray("faulty")), Arrays.stream(tag.getIntArray("faults_at"))
				.limit(MAX_OFFENDERS)
				.boxed()
				.toList(), tag.getInt("cells"), Direction.byName(tag.getString("shaft")), tag.getBoolean("fuelled"),
			tag.getBoolean("measured"), figures, tag.getFloat("fuel"), Arrays.stream(tag.getIntArray("gaps"))
				.limit(MOST_GAPS)
				.boxed()
				.toList(), loadRuns(tag.getList("runs", Tag.TAG_COMPOUND)));
	}

	private static List<DesignerRun> loadRuns(ListTag tag) {
		List<DesignerRun> runs = new ArrayList<>();
		for (int i = 0; i < tag.size() && i < PackSize.values().length; i++)
			runs.add(DesignerRun.load(tag.getCompound(i)));
		return List.copyOf(runs);
	}
}
