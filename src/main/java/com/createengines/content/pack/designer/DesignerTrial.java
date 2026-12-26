package com.createengines.content.pack.designer;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.engine.EngineBench;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.BenchRun;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A build being tried out on a designer: a copy of it, at the designer's size, with a throttle and a load in a player's hands.
 * The player's screen says where they are every few ticks, and is told how the engine turns. Nothing of the build is used up.
 * It stops when the screen stops asking.
 */
final class DesignerTrial {

	/** Ticks it runs on after the screen last asked. */
	private static final int PATIENCE = 40;
	/** Most ticks spent waiting for the engine to have its curve, from which the run is made. */
	private static final int CURVE_LIMIT = 1200;
	/** Ticks between words to the screen. */
	private static final int TELL_EVERY = 2;

	private final PackedEngine preview;
	private @Nullable BenchRun run;
	private @Nullable EngineSummary like;
	private @Nullable ServerPlayer player;
	private int container;
	private float throttle, load;
	private int ran, unheard;

	private DesignerTrial(PackedEngine preview) {
		this.preview = preview;
	}

	/** Null when the design would not start. */
	static @Nullable DesignerTrial start(Level world, BlockPos at, PackedDesign design, PackSize size) {
		PackedEngine preview = PackedEngine.start(world, at, design, size);
		return preview == null ? null : new DesignerTrial(preview);
	}

	/** Where the player has the throttle and the load now. */
	void control(ServerPlayer by, int menu, float openness, float braking) {
		player = by;
		container = menu;
		throttle = openness;
		load = braking;
		unheard = 0;
	}

	/** One tick. Returns false once the run is over. */
	boolean tick() {
		if (player == null || ++unheard > PATIENCE || player.containerMenu.containerId != container)
			return false;
		ran++;
		if (run == null) {
			preview.tick();
			EngineController engine = preview.crank()
				.controller();
			EngineSummary said = preview.summary();
			if (engine == null || said == null || said.firingAngles().length == 0 || !engine.curve()
				.complete())
				return ran < CURVE_LIMIT;
			run = EngineBench.run(engine);
			like = said;
		}
		run.tick(throttle, load);
		if (ran % TELL_EVERY == 0)
			tell();
		return true;
	}

	private void tell() {
		// Shaft speed, as a placed pack reports and is heard
		float rpm = (float) (run.rpm() * EngineController.speedScale());
		EngineState state = run.stalled() ? EngineState.STALLED : load > 0.95f ? EngineState.OVERLOADED : EngineState.RUNNING;
		EngineSummary heard = like.tried(state, rpm, load, (float) run.temperature());
		PacketDistributor.sendToPlayer(player,
			new DesignerTrialState(container, rpm, heard.write()));
	}

	void close() {
		preview.close();
		if (player != null)
			PacketDistributor.sendToPlayer(player, DesignerTrialState.stopped(container));
	}
}
