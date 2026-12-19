package com.createengines.content.rotor;

import java.util.function.Consumer;

import com.createengines.content.EnginePoses;

import com.createengines.content.StructureCulling;
import com.createengines.registry.CEPartialModels;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The inside of a rotor housing: the shaft with its eccentric turning, and the rotor riding on the eccentric. Both are
 * posed on the CPU each frame from the same drawn crank angle, so they stay in step with the rest of the crankshaft.
 */
public class RotorHousingVisual extends AbstractBlockEntityVisual<RotorHousingBlockEntity>
	implements SimpleDynamicVisual {

	private final TransformedInstance eccentric;
	/** One instance for each kind of rotor; only the fitted one shows. */
	private final TransformedInstance[] rotors;
	/** The wear mode's: the seals sprung out of a housing whose set has failed. Hidden unless it has. */
	private final TransformedInstance wreck;
	/** The Plasma Injection System, over the static model's plug. Hidden unless one is fitted. */
	private final TransformedInstance plasma;
	/** The injector assist, on the static model's injector. Hidden unless one is fitted. */
	private final TransformedInstance assist;
	private final Axis axis;
	private boolean wrecked;

	public RotorHousingVisual(VisualizationContext context, RotorHousingBlockEntity blockEntity, float partialTick) {
		super(context, blockEntity, partialTick);
		axis = blockState.getValue(BlockStateProperties.AXIS);
		eccentric = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(CEPartialModels.ROTOR_ECCENTRIC))
			.createInstance();
		rotors = new TransformedInstance[CEPartialModels.rotors().length];
		for (int i = 0; i < rotors.length; i++)
			rotors[i] = instancerProvider()
				.instancer(InstanceTypes.TRANSFORMED, Models.partial(CEPartialModels.rotors()[i]))
				.createInstance();
		wreck = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(CEPartialModels.ROTOR_WRECK))
			.createInstance();
		wrecked = blockEntity.showsApexFailed();
		layWreck();
		plasma = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(CEPartialModels.ROTOR_PLASMA))
			.createInstance();
		plasma.setIdentityTransform()
			.translate(getVisualPosition())
			.mul(EnginePoses.housingFrame(axis))
			.setChanged();
		assist = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(CEPartialModels.ROTOR_ASSIST))
			.createInstance();
		assist.setIdentityTransform()
			.translate(getVisualPosition())
			.mul(EnginePoses.housingFrame(axis))
			.setChanged();
		animate();
	}

	/** Lays the wreck when the seals fail, and takes it away when a new set goes in; nothing in between. */
	private void layWreck() {
		wreck.setVisible(wrecked);
		wreck.setIdentityTransform()
			.translate(getVisualPosition())
			.mul(EnginePoses.axisFrame(axis))
			.setChanged();
	}

	@Override
	public void beginFrame(DynamicVisual.Context context) {
		// Posed from the render time, so it is exact again the frame it comes back into view
		if (!StructureCulling.visible(level, pos, context.frustum(), isVisible(context.frustum())))
			return;
		animate();
	}

	private void animate() {
		if (wrecked != blockEntity.showsApexFailed()) {
			wrecked = !wrecked;
			layWreck();
			relight(wreck);
		}
		float renderTime = AnimationTickHolder.getRenderTime(level);
		eccentric.setIdentityTransform()
			.translate(getVisualPosition())
			.mul(EnginePoses.rotatingPart(axis, EnginePoses.crankAngle(blockEntity, renderTime)))
			.setChanged();
		plasma.setVisible(blockEntity.hasPlasma() && blockEntity.getBlockState()
			.getValue(RotorHousingBlock.HAS_SPARK_PLUG));
		assist.setVisible(blockEntity.hasAssist() && blockEntity.getBlockState()
			.getValue(RotorHousingBlock.HAS_INJECTOR));
		// A rotor is only there if one has been fitted
		boolean fitted = blockEntity.getBlockState()
			.getValue(RotorHousingBlock.HAS_ROTOR);
		int which = CEPartialModels.rotorIndex(blockEntity.getBlockState());
		for (int i = 0; i < rotors.length; i++) {
			rotors[i].setVisible(fitted && i == which);
			rotors[i].setIdentityTransform()
				.translate(getVisualPosition())
				.mul(EnginePoses.rotor(blockEntity, renderTime))
				.setChanged();
		}
	}

	@Override
	public void updateLight(float partialTick) {
		relight(eccentric, wreck, plasma, assist);
		relight(rotors);
	}

	@Override
	protected void _delete() {
		eccentric.delete();
		for (TransformedInstance instance : rotors)
			instance.delete();
		wreck.delete();
		plasma.delete();
		assist.delete();
	}

	@Override
	public void collectCrumblingInstances(Consumer<Instance> consumer) {
		consumer.accept(eccentric);
		for (TransformedInstance instance : rotors)
			consumer.accept(instance);
		consumer.accept(wreck);
		consumer.accept(plasma);
		consumer.accept(assist);
	}
}
