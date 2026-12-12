package com.createengines.content.differential;

import com.createengines.advancement.Operators;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * A second value box on a differential. Create sends a setting to the first box with the matching network id, and a scroll
 * value saves itself under one fixed key, so this one has its own id and saves (and copies to a clipboard) under
 * {@code key}.
 */
class SecondDial extends ScrollValueBehaviour {

	private final BehaviourType<ScrollValueBehaviour> type;
	private final String key;

	SecondDial(Component label, SmartBlockEntity be, ValueBoxTransform box, BehaviourType<ScrollValueBehaviour> type,
			   String key) {
		super(label, be, box);
		this.type = type;
		this.key = key;
	}

	@Override
	public BehaviourType<?> getType() {
		return type;
	}

	@Override
	public int netId() {
		return 1;
	}

	@Override
	public String getClipboardKey() {
		return key;
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		CompoundTag own = new CompoundTag();
		super.write(own, registries, clientPacket);
		nbt.put(key, own);
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		if (nbt.contains(key))
			super.read(nbt.getCompound(key), registries, clientPacket);
	}

	@Override
	public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
		Operators.record(getWorld(), getPos(), player);
		super.setValueSettings(player, settings, ctrlDown);
	}
}
