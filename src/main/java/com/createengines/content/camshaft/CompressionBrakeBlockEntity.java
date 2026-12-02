package com.createengines.content.camshaft;

import java.util.List;

import com.createengines.content.BrakeReport;
import com.createengines.content.GoggleLines;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the engine last told a {@link CompressionBrakeBlock}: the signal on it, whether the camshaft's fuel is cut, how
 * hard it is braking and what it is taking from the network. All of it is said again by the engine, so none is saved.
 */
public class CompressionBrakeBlockEntity extends CamshaftBlockEntity {

	private final BrakeReport report = new BrakeReport();
	private boolean cut;

	public CompressionBrakeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/**
	 * @param signal   the redstone strength at the camshaft's brakes
	 * @param strength how hard it brakes, 0 to 1: nothing while the fuel is not cut
	 * @param fuelCut  whether the camshaft's fuel is cut
	 * @param stress   the stress the braking engine puts on its network, SU
	 */
	public void report(int signal, float strength, boolean fuelCut, float stress) {
		boolean changed = report.read(signal, strength, stress) || fuelCut != cut;
		cut = fuelCut;
		if (report.due(changed, level == null ? 0 : level.getGameTime()))
			sendData();
	}

	/** The redstone strength the engine last read at the brake. */
	public int signal() {
		return report.signal();
	}

	/** How hard it is braking, 0 to 1. */
	public float strength() {
		return report.strength();
	}

	/** The stress the braking engine was putting on its network, SU. */
	public float stress() {
		return report.stress();
	}

	@Override
	public void detachFromEngine() {
		super.detachFromEngine();
		cut = false;
		if (report.clear())
			sendData();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (!clientPacket)
			return;
		report.write(tag);
		tag.putBoolean("BrakeCut", cut);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (!clientPacket)
			return;
		report.load(tag);
		cut = tag.getBoolean("BrakeCut");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.compression_brake")
			.forGoggles(tooltip);
		if (report.signal() == 0)
			GoggleLines.add(CELang.translate("goggles.brake.off")
				.style(ChatFormatting.GRAY), tooltip, 1);
		else if (!cut)
			GoggleLines.add(CELang.translate("goggles.compression_brake.fuelled")
				.style(ChatFormatting.RED), tooltip, 1);
		else
			report.lines(tooltip);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.compression_brake.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		return true;
	}
}
