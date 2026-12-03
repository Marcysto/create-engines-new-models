package com.createengines.content.governor;

import java.util.List;

import com.createengines.registry.CELang;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A speed dial on a governor: any exact speed up to a standard engine's limit, and coarse steps above it, up to
 * Create's RPM limit where that is higher than {@link GovernorBlockEntity#MAX_TARGET}.
 */
class GovernedSpeedBehaviour extends ScrollValueBehaviour {

	private final BehaviourType<ScrollValueBehaviour> type;

	GovernedSpeedBehaviour(Component label, SmartBlockEntity be, ValueBoxTransform slot,
		BehaviourType<ScrollValueBehaviour> type, int standard) {
		super(label, be, slot);
		this.type = type;
		between(GovernorBlockEntity.MIN_TARGET, GovernorBlockEntity.MAX_TARGET);
		value = standard;
		withFormatter(v -> v + " RPM");
	}

	@Override
	public BehaviourType<?> getType() {
		return type;
	}

	/** Two rows: any exact speed up to a standard engine's limit, and coarse steps for a raised one. */
	@Override
	public ValueSettingsBoard createBoard(Player player, BlockHitResult hitResult) {
		return new ValueSettingsBoard(label, GovernorBlockEntity.EXACT_MAX, 16,
			List.of(CELang.translate("value.governed_speed.exact")
				.component(),
				coarseLabel()),
			new ValueSettingsFormatter(
				settings -> Component.literal(Math.min(rpmOf(settings), GovernorBlockEntity.maxTarget()) + " RPM")));
	}

	@Override
	public ValueSettings getValueSettings() {
		int rpm = getValue();
		return rpm <= GovernorBlockEntity.EXACT_MAX ? new ValueSettings(0, rpm) : new ValueSettings(1, rpm / coarseStep());
	}

	@Override
	public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
		int rpm = Mth.clamp(rpmOf(settings), GovernorBlockEntity.MIN_TARGET, GovernorBlockEntity.maxTarget());
		if (rpm == getValue())
			return;
		setValue(rpm);
		playFeedbackSound(this);
	}

	/** The top is read on every change: Create's limit is a server setting and can change while the world runs. */
	@Override
	public void setValue(int value) {
		between(GovernorBlockEntity.MIN_TARGET, GovernorBlockEntity.maxTarget());
		super.setValue(value);
	}

	/** The speed a value panel selection stands for: exact in the first row, in steps of 5 in the second. */
	private static int rpmOf(ValueSettings settings) {
		return settings.row() == 0 ? settings.value() : settings.value() * coarseStep();
	}

	/** The speed between neighbours in the coarse row: five, wider if that would not reach the top. */
	private static int coarseStep() {
		return Math.max(GovernorBlockEntity.COARSE_STEP,
			Mth.positiveCeilDiv(GovernorBlockEntity.maxTarget(), GovernorBlockEntity.EXACT_MAX));
	}

	private static Component coarseLabel() {
		int step = coarseStep();
		return step == GovernorBlockEntity.COARSE_STEP ? CELang.translate("value.governed_speed.coarse")
			.component()
			: CELang.translate("value.governed_speed.steps", step)
				.component();
	}
}
