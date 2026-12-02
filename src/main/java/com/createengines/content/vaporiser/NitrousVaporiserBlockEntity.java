package com.createengines.content.vaporiser;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.config.CEClientConfig;
import com.createengines.content.GoggleLines;
import com.createengines.content.effects.BlowOffCrowd;
import com.createengines.content.effects.GlowParticleOptions;
import com.createengines.content.effects.Pitches;
import com.createengines.content.airflow.IntakeCoreBlock;
import com.createengines.engine.sim.Nitrous;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CELang;
import com.createengines.registry.CESounds;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The liquid a Nitrous Vaporiser holds, and whether it is switched on. It does no work of its own: an engine breathing through it
 * asks {@link #ready()} and takes what it boils off with {@link #draw}. Only liquid nitrous oxide goes in, and only on a side
 * face; the two ends carry the intake air.
 */
public class NitrousVaporiserBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	public static final int CAPACITY = 1000;

	/** Client only: the sprays heard lately, so a bank of vaporisers switched together does not add up to a roar. */
	private static final BlowOffCrowd SPRAYS = new BlowOffCrowd();

	protected SmartFluidTankBehaviour liquid;
	/** Client only: whether it was spraying when last looked at; {@code null} until the first look, which makes no sound. */
	private @Nullable Boolean spraying;

	public NitrousVaporiserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		liquid = SmartFluidTankBehaviour.single(this, CAPACITY);
		liquid.getPrimaryHandler()
			.setValidator(CEFluids::isNitrous);
		behaviours.add(liquid);
	}

	@Override
	public void tick() {
		super.tick();
		if (level != null && level.isClientSide) {
			hear();
			shedVapour();
		}
	}

	/** Cold vapour that pours off the drum's sides and sinks, like dry ice; more while it sprays. Off with the particles setting. */
	private void shedVapour() {
		if (!CEClientConfig.particles())
			return;
		float fill = (float) tank().getFluidAmount() / CAPACITY;
		int count = VaporiserVapour.count(VaporiserVapour.perTick(fill, ready()), level.random.nextFloat());
		Direction.Axis axis = getBlockState().getValue(IntakeCoreBlock.AXIS);
		for (int i = 0; i < count; i++) {
			// A side face of the drum (never an end), and a spot on it a little off the surface
			Direction side;
			do
				side = Direction.values()[level.random.nextInt(6)];
			while (side.getAxis() == axis);
			double[] at = {worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5};
			for (Direction.Axis a : Direction.Axis.values())
				at[a.ordinal()] += a == side.getAxis() ? side.getAxisDirection()
					.getStep() * 0.53 : (level.random.nextDouble() - 0.5) * 0.6;
			level.addParticle(GlowParticleOptions.mist(0xF2FBFF, 0x9CC8EE, 0.11f, 0.4f, 1.6f, 38), at[0], at[1], at[2],
				side.getStepX() * 0.012 + (level.random.nextDouble() - 0.5) * 0.01, -0.03 - level.random.nextDouble() * 0.015,
				side.getStepZ() * 0.012 + (level.random.nextDouble() - 0.5) * 0.01);
		}
	}

	/** The spray as it opens and the cut-off as it shuts, heard from the block; a world just loaded makes none. */
	private void hear() {
		boolean now = ready();
		Boolean before = spraying;
		spraying = now;
		if (before == null || before == now || CEClientConfig.boostVolume() <= 0)
			return;
		float share = SPRAYS.share(level.getGameTime(), worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
		if (share > 0)
			level.playLocalSound(worldPosition, (now ? CESounds.NITROUS_SPRAY : CESounds.NITROUS_CUTOFF).get(), SoundSource.BLOCKS,
				share * CEClientConfig.boostVolume(), Pitches.near(1, level.random.nextFloat()), false);
	}

	public SmartFluidTank tank() {
		return liquid.getPrimaryHandler();
	}

	/** The liquid inlet: any side face, never the two ends the air goes through. */
	public @Nullable IFluidHandler fluidCapability(@Nullable Direction side) {
		if (side != null && side.getAxis() == getBlockState().getValue(IntakeCoreBlock.AXIS))
			return null;
		return liquid.getCapability();
	}

	/** Switched on by a redstone signal. */
	public boolean switchedOn() {
		return level != null && level.hasNeighborSignal(worldPosition);
	}

	/** Switched on and holding liquid: the cylinders downstream breathe nitrous. */
	public boolean ready() {
		return switchedOn() && !tank().isEmpty();
	}

	/** Boils off up to {@code millibuckets} of liquid, and says how much there was. Nothing while switched off. */
	public int draw(int millibuckets) {
		if (millibuckets <= 0 || !switchedOn())
			return 0;
		return tank().drain(millibuckets, IFluidHandler.FluidAction.EXECUTE)
			.getAmount();
	}

	/** What an engine breathing through this vaporiser draws on: the gas is there while it is switched on and holds liquid. */
	public Nitrous.Feed feed() {
		return new Nitrous.Feed() {
			@Override
			public boolean ready() {
				return !isRemoved() && NitrousVaporiserBlockEntity.this.ready();
			}

			@Override
			public int draw(int millibuckets) {
				return NitrousVaporiserBlockEntity.this.draw(millibuckets);
			}
		};
	}

	/** What a comparator reads: 0 when empty, 1 to 15 as it fills, 15 only when full. */
	public int comparatorSignal() {
		int amount = tank().getFluidAmount();
		return amount <= 0 ? 0 : 1 + (int) (14L * Math.min(amount, CAPACITY) / CAPACITY);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.nitrous_vaporiser")
			.forGoggles(tooltip);
		if (tank().isEmpty())
			GoggleLines.add(CELang.translate("goggles.nitrous_vaporiser.empty")
				.style(ChatFormatting.RED), tooltip, 1);
		boolean on = switchedOn();
		GoggleLines.add(CELang.translate(on ? "goggles.nitrous_vaporiser.on" : "goggles.nitrous_vaporiser.off")
			.style(on ? ChatFormatting.AQUA : ChatFormatting.GRAY), tooltip, 1);
		if (!tank().isEmpty())
			GoggleLines.add(CELang.translate("goggles.nitrous_vaporiser.lasts", Math.round(tank().getFluidAmount() / Nitrous.DRAW_PER_FIRING))
				.style(ChatFormatting.GRAY), tooltip, 1);
		if (isPlayerSneaking)
			GoggleLines.add(CELang.translate("goggles.nitrous_vaporiser.hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
		containedFluidTooltip(tooltip, isPlayerSneaking, liquid.getCapability());
		return true;
	}
}
