package com.createengines.content.differential;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.engine.sim.DifferentialSplit;
import com.createengines.engine.sim.DifferentialSplit.Split;
import com.createengines.registry.CELang;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A {@link CentreDifferentialBlock}'s shares: the {@link DifferentialBlockEntity}'s, with the loads weighted by a second
 * dial, the share of the torque the negative (west or north) output gets, 30 to 70%.
 */
public class CentreDifferentialBlockEntity extends DifferentialBlockEntity {

	private static final BehaviourType<ScrollValueBehaviour> SPLIT_TYPE = new BehaviourType<>("torque_split");
	public static final int MIN_DIAL = (int) Math.round(DifferentialSplit.MIN_TO_LEFT * 100);
	public static final int MAX_DIAL = (int) Math.round(DifferentialSplit.MAX_TO_LEFT * 100);
	public static final int DEFAULT_DIAL = 50;

	public ScrollValueBehaviour splitDial;

	public CentreDifferentialBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		splitDial = new SecondDial(CELang.translate("value.torque_split")
			.component(), this, new DifferentialValueBox(4.5), SPLIT_TYPE, "TorqueSplit");
		splitDial.between(MIN_DIAL, MAX_DIAL);
		splitDial.value = DEFAULT_DIAL;
		splitDial.withFormatter(v -> v + "%");
		splitDial.withCallback(v -> look());
		behaviours.add(splitDial);
	}

	@Override
	protected double dialHeight() {
		return 11.5;
	}

	private int toLeft() {
		return splitDial == null ? DEFAULT_DIAL : splitDial.getValue();
	}

	@Override
	protected Split freeSplit(double leftLoad, double rightLoad) {
		return DifferentialSplit.split(leftLoad, rightLoad, bias(), toLeft() / 100d);
	}

	@Override
	protected void addDialLine(List<Component> tooltip) {
		super.addDialLine(tooltip);
		GoggleLines.add(CELang.translate("goggles.centre_differential.split", toLeft(), 100 - toLeft())
			.style(ChatFormatting.DARK_AQUA), tooltip, 1);
	}

	@Override
	protected String titleKey() {
		return "goggles.centre_differential";
	}

	@Override
	protected String hintKey() {
		return "goggles.centre_differential.hint";
	}
}
