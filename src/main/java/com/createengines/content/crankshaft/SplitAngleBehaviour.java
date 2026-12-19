package com.createengines.content.crankshaft;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * A throw's split angle: how far its second pin is set round from its first, for the rods that ride a split pin. A type of
 * its own, so that it sits on the same block as the throw angle's {@link ScrollValueBehaviour}.
 */
public class SplitAngleBehaviour extends ScrollValueBehaviour {

	public static final BehaviourType<SplitAngleBehaviour> TYPE = new BehaviourType<>("splitAngle");

	public SplitAngleBehaviour(Component label, SmartBlockEntity be, ValueBoxTransform slot) {
		super(label, be, slot);
	}

	private static final String KEY = "SplitAngle";

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	/** Create sends a player's setting to the first value box whose network id matches; the throw angle's is 0. */
	@Override
	public int netId() {
		return 1;
	}

	/** Create's clipboard copies settings under this key, so each dial of a block needs its own. */
	@Override
	public String getClipboardKey() {
		return KEY;
	}

	/** Every scroll value saves under the same key, and the throw angle is one already: this one keeps its own. */
	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		CompoundTag scratch = new CompoundTag();
		super.write(scratch, registries, clientPacket);
		// Nothing is written for a throw with no split, so an engine without split pins sends and saves what it did before
		if (scratch.getInt("ScrollValue") != 0)
			nbt.putInt(KEY, scratch.getInt("ScrollValue"));
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		CompoundTag scratch = new CompoundTag();
		scratch.putInt("ScrollValue", nbt.contains(KEY) ? nbt.getInt(KEY) : 0);
		super.read(scratch, registries, clientPacket);
	}
}
