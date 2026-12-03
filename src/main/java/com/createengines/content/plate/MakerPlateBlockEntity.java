package com.createengines.content.plate;

import java.util.List;

import com.createengines.content.CasingPaint;
import com.createengines.content.GoggleLines;
import com.createengines.content.display.EngineReadout;
import com.createengines.engine.EngineController;
import com.createengines.engine.sim.PlateClass;
import com.createengines.engine.sim.PlateFigures;
import com.createengines.registry.CELang;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What is stamped on a Maker's Plate: the engine's name, who built it, and the figures from its last measured run. It also
 * keeps, out of sight, the engine's figures as built and as new when it was stamped, and every {@link #CHECK_TICKS} the
 * server compares them with the engine's as-new figures now: when the build has changed since, the stamp is out of date
 * ({@link PlateClass#stale}). Wear never counts, since both are as new.
 */
public class MakerPlateBlockEntity extends BlockEntity implements IHaveGoggleInformation {

	public static final int NAME_LIMIT = 24;
	/** Ticks between two checks of whether the stamp is still the engine's. */
	public static final int CHECK_TICKS = 40;

	private String name = "";
	private String builder = "";
	private PlateFigures figures = PlateFigures.NONE;
	/** The enamel, see {@link PlateFinish}: none on either is bare brass, as every plate was before it could be dyed. */
	private CasingPaint face = CasingPaint.NONE;
	private CasingPaint rim = CasingPaint.NONE;
	private boolean glow;
	/**
	 * The engine as built and as new when it was stamped; none on a plate stamped before plates kept it, or before the engine's
	 * as-new figures were measured, which then takes the engine as it is the first time it can be read.
	 */
	private PlateFigures reference = PlateFigures.NONE;
	private boolean stale;
	private int ticks;

	public MakerPlateBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public String name() {
		return name;
	}

	public String builder() {
		return builder;
	}

	public PlateFigures figures() {
		return figures;
	}

	public CasingPaint facePaint() {
		return face;
	}

	public CasingPaint rimPaint() {
		return rim;
	}

	public boolean glows() {
		return glow;
	}

	/** Whether the engine has been changed since the plate was stamped. */
	public boolean stale() {
		return stale;
	}

	public PlateFigures reference() {
		return reference;
	}

	/** The plate's rating, 0 when it is not stamped (see {@link PlateClass}). */
	public int rating() {
		return PlateClass.rating(figures, EngineController.speedScale());
	}

	public void finish(CasingPaint face, CasingPaint rim, boolean glow) {
		this.face = face;
		this.rim = rim;
		this.glow = glow;
		changed();
	}

	public void setNameAndBuilder(String name, String builder) {
		this.name = PlateFigures.cleanName(name, NAME_LIMIT);
		this.builder = PlateFigures.cleanName(builder, NAME_LIMIT);
		changed();
	}

	public void stamp(PlateFigures figures) {
		stamp(figures, null);
	}

	/** Stamps the figures, with the engine's as-new figures to tell a later change by (null while they are measured). */
	public void stamp(PlateFigures figures, PlateFigures asNew) {
		this.figures = figures;
		this.reference = asNew == null ? PlateFigures.NONE : asNew;
		this.stale = false;
		changed();
	}

	/** Server side: now and then, whether the engine behind is still the one stamped. */
	public void serverTick() {
		if (level == null || level.isClientSide || !figures.stamped() || ++ticks % CHECK_TICKS != 0)
			return;
		EngineController engine = MakerPlateBlock.engineBehind(level, worldPosition, getBlockState());
		PlateFigures now = engine == null ? null : engine.asNewFigures();
		// No engine to read, or its as-new figures being measured: the stamp stays as it is
		if (now == null)
			return;
		if (!reference.stamped()) {
			reference = now;
			setChanged();
			return;
		}
		boolean next = PlateClass.stale(reference, now);
		if (next != stale) {
			stale = next;
			changed();
		}
	}

	private void changed() {
		setChanged();
		if (level != null)
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putString("Name", name);
		tag.putString("Builder", builder);
		tag.putIntArray("Figures", figures.pack());
		// Only a finished plate writes these, so a bare one saves exactly as it did before plates could be dyed
		if (face != CasingPaint.NONE)
			tag.putString("Face", face.getSerializedName());
		if (rim != CasingPaint.NONE)
			tag.putString("Rim", rim.getSerializedName());
		if (glow)
			tag.putBoolean("Glow", true);
		if (reference.stamped())
			tag.putIntArray("Reference", reference.pack());
		if (stale)
			tag.putBoolean("Stale", true);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		name = PlateFigures.cleanName(tag.getString("Name"), NAME_LIMIT);
		builder = PlateFigures.cleanName(tag.getString("Builder"), NAME_LIMIT);
		figures = PlateFigures.unpack(tag.getIntArray("Figures"));
		face = CasingPaint.byName(tag.getString("Face"));
		rim = CasingPaint.byName(tag.getString("Rim"));
		glow = tag.getBoolean("Glow");
		reference = PlateFigures.unpack(tag.getIntArray("Reference"));
		stale = tag.getBoolean("Stale");
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The compact form of a number the plate shows: 1.25k for 1250. */
	public static String compact(float value) {
		if (value >= 10000)
			return String.format(java.util.Locale.ROOT, "%.1fk", value / 1000);
		if (value >= 1000)
			return String.format(java.util.Locale.ROOT, "%.2fk", value / 1000);
		return String.format(java.util.Locale.ROOT, "%.0f", value);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CELang.translate("goggles.plate")
			.forGoggles(tooltip);
		GoggleLines.add(CELang.translate("goggles.plate.name", name.isEmpty() ? CELang.translate("goggles.plate.unnamed")
				.string() : name)
			.style(ChatFormatting.GOLD), tooltip, 1);
		if (!builder.isEmpty())
			GoggleLines.add(CELang.translate("goggles.plate.builder", builder)
				.style(ChatFormatting.GRAY), tooltip, 1);
		if (!figures.stamped()) {
			GoggleLines.add(CELang.translate("goggles.plate.blank")
				.style(ChatFormatting.DARK_GRAY), tooltip, 1);
			return true;
		}
		GoggleLines.add(CELang.translate("goggles.plate.torque", compact(figures.peakTorque()), figures.torqueRpm())
			.style(ChatFormatting.AQUA), tooltip, 1);
		GoggleLines.add(CELang.translate("goggles.plate.power", compact(figures.peakPower()), figures.powerRpm(),
				EngineReadout.hp(EngineReadout.horsepower(figures.peakPower())))
			.style(ChatFormatting.GREEN), tooltip, 1);
		int rating = rating();
		PlateClass.Tier tier = PlateClass.tier(rating);
		if (tier != null)
			GoggleLines.add(CELang.translate("goggles.plate.class", tier.label(), rating)
				.style(ChatFormatting.GOLD), tooltip, 1);
		if (stale)
			GoggleLines.add(CELang.translate("goggles.plate.stale")
				.style(ChatFormatting.RED), tooltip, 1);
		return true;
	}
}
