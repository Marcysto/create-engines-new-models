package com.createengines.content.pack.designer;

import org.jetbrains.annotations.Nullable;

import com.createengines.CreateEngines;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * How a build being tried out turns, told to the screen of the player trying it.
 *
 * @param container the menu it is for
 * @param shaft     the speed of its shaft, rotations a minute
 * @param engine    the engine as it sounds, an {@code EngineSummary}; empty once the run is over
 */
public record DesignerTrialState(int container, float shaft, CompoundTag engine) implements CustomPacketPayload {

	public static final Type<DesignerTrialState> TYPE = new Type<>(CreateEngines.asResource("designer_trial"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DesignerTrialState> CODEC =
		StreamCodec.of(DesignerTrialState::write, DesignerTrialState::read);

	/** On the client: the last word, for the screen to read. */
	private static @Nullable DesignerTrialState latest;

	static DesignerTrialState stopped(int container) {
		return new DesignerTrialState(container, 0, new CompoundTag());
	}

	public boolean running() {
		return !engine.isEmpty();
	}

	/** On the client: the last thing said to the menu {@code container} about its run, or null with none running. */
	public static @Nullable DesignerTrialState latest(int container) {
		return latest != null && latest.container == container && latest.running() ? latest : null;
	}

	public static void forget() {
		latest = null;
	}

	private static void write(RegistryFriendlyByteBuf buffer, DesignerTrialState state) {
		buffer.writeVarInt(state.container);
		buffer.writeFloat(state.shaft);
		buffer.writeNbt(state.engine);
	}

	private static DesignerTrialState read(RegistryFriendlyByteBuf buffer) {
		int container = buffer.readVarInt();
		float shaft = buffer.readFloat();
		CompoundTag engine = buffer.readNbt();
		return new DesignerTrialState(container, shaft, engine == null ? new CompoundTag() : engine);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	static void register(PayloadRegistrar registrar) {
		registrar.playToClient(TYPE, CODEC, (payload, context) -> latest = payload);
	}
}
