package com.createengines.content.crankshaft;

import java.util.function.Consumer;

import com.createengines.content.EnginePoses;
import com.createengines.content.RotatingPartVisual;
import com.createengines.registry.CEPartialModels;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;

public class CrankshaftVisual extends RotatingPartVisual<CrankshaftBlockEntity> {

	/**
	 * A throw's split pin: the hub that turns with the throw angle, then the two pins, each half the split angle off it. Always
	 * made, and only the ones wanted shown, so fitting or taking off a pin needs no new visual. Null in a plain journal.
	 */
	private TransformedInstance hub;
	private TransformedInstance low;
	private TransformedInstance high;
	private Boolean lastSplit;
	private double lastSplitAngle;

	public CrankshaftVisual(VisualizationContext context, CrankshaftBlockEntity blockEntity, float partialTick) {
		super(context, blockEntity, partialTick, CEPartialModels.crank(blockEntity.getBlockState()));
		if (blockEntity.getBlockState()
			.getBlock() instanceof CrankThrowBlock) {
			hub = instance(CEPartialModels.splitHub(blockState));
			low = instance(CEPartialModels.splitLow(blockState));
			high = instance(CEPartialModels.splitHigh(blockState));
			// The base class posed the part before these existed
			placed(angle(AnimationTickHolder.getRenderTime(level)));
		}
	}

	private TransformedInstance instance(PartialModel model) {
		return instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(model))
			.createInstance();
	}

	@Override
	protected float angle(float renderTime) {
		return EnginePoses.crankAngle(blockEntity, renderTime);
	}

	@Override
	protected boolean extrasChanged() {
		return hub != null && (lastSplit == null || lastSplit != blockEntity.hasSplitPin()
			|| lastSplitAngle != blockEntity.splitAngle());
	}

	@Override
	protected void placed(float angle) {
		if (hub == null)
			return;
		boolean split = blockEntity.hasSplitPin();
		lastSplit = split;
		lastSplitAngle = blockEntity.splitAngle();
		// A split throw is drawn as hub and two pins in place of the one whole model
		part.setVisible(!split);
		part.setChanged();
		float half = (float) lastSplitAngle / 2;
		set(hub, split, EnginePoses.rotatingPart(axis, angle));
		set(low, split, EnginePoses.rotatingPart(axis, angle - half));
		set(high, split, EnginePoses.rotatingPart(axis, angle + half));
	}

	private void set(TransformedInstance instance, boolean visible, org.joml.Matrix4f pose) {
		instance.setVisible(visible);
		instance.setIdentityTransform()
			.translate(getVisualPosition())
			.mul(pose)
			.setChanged();
	}

	@Override
	public void updateLight(float partialTick) {
		super.updateLight(partialTick);
		if (hub != null)
			relight(hub, low, high);
	}

	@Override
	protected void _delete() {
		super._delete();
		if (hub != null) {
			hub.delete();
			low.delete();
			high.delete();
		}
	}

	@Override
	public void collectCrumblingInstances(Consumer<Instance> consumer) {
		super.collectCrumblingInstances(consumer);
		if (hub != null) {
			consumer.accept(hub);
			consumer.accept(low);
			consumer.accept(high);
		}
	}
}
