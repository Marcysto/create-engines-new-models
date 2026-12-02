package com.createengines.content.exhaust;

import java.util.List;

import com.createengines.content.BrakeReport;
import com.createengines.content.GoggleLines;
import com.createengines.engine.topology.EngineMember;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the engine last told an {@link ExhaustBrakeBlock}: the signal on its line, how many rotors it serves and what
 * they take from the network. All of it is said again by the engine, so none is saved.
 */
public class ExhaustBrakeBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, EngineMember {

	private final BrakeReport report = new BrakeReport();
	private boolean onEngine;
	private int rotors;

	public ExhaustBrakeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	/**
	 * @param primary the engine's primary crankshaft
	 * @param signal  the strongest redstone at the exhaust brakes of this line
	 * @param rotors  how many rotors breathe out through the line
	 * @param stress  the stress the braking engine puts on its network, SU
	 */
	public void report(BlockPos primary, int signal, int rotors, float stress) {
		float strength = rotors == 0 ? 0 : signal / 15f;
		boolean changed = report.read(signal, strength, stress) || !onEngine || rotors != this.rotors;
		onEngine = true;
		this.rotors = rotors;
		if (report.due(changed, level == null ? 0 : level.getGameTime()))
			sendData();
	}

	/** The redstone strength the engine last read on this line. */
	public int signal() {
		return report.signal();
	}

	/** How many rotors breathe out through this line. */
	public int rotors() {
		return rotors;
	}

	/** The stress the braking engine was putting on its network, SU. */
	public float stress() {
		return report.stress();
	}

	@Override
	public void detachFromEngine() {
		if (!onEngine)
			return;
		onEngine = false;
		rotors = 0;
		report.clear();
		sendData();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (!clientPacket)
			return;
		report.write(tag);
		tag.putBoolean("BrakeOnEngine", onEngine);
		tag.putInt("BrakeRotors", rotors);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (!clientPacket)
			return;
		report.load(tag);
		onEngine = tag.getBoolean("BrakeOnEngine");
		rotors = tag.getInt("BrakeRotors");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.exhaust_brake")
			.forGoggles(tooltip);
		if (!onEngine || rotors == 0)
			GoggleLines.add(CELang.translate("goggles.exhaust_brake.no_rotors")
				.style(ChatFormatting.RED), tooltip, 1);
		else {
			GoggleLines.add(CELang.translate("goggles.exhaust_brake.rotors", rotors)
				.style(ChatFormatting.GRAY), tooltip, 1);
			if (report.signal() == 0)
				GoggleLines.add(CELang.translate("goggles.brake.off")
					.style(ChatFormatting.GRAY), tooltip, 1);
			else
				report.lines(tooltip);
		}
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.exhaust_brake.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		return true;
	}
}
