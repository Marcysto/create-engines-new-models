package com.createengines.content.airflow;

import com.createengines.content.PartShapes;
import com.createengines.registry.CEBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * A carburetor: a length of intake pipe that mixes the fuel itself. Every cylinder on its intake network gets its shot from
 * the air it drew in, at a fixed rich mixture ({@link CarburetorBlockEntity#MIXTURE}), when an injector would have given it,
 * so the heads need no Fuel Injector. It has no dial: a setting would only make it a MAF sensor for less.
 */
public class CarburetorBlock extends SensorBlock<CarburetorBlockEntity> {

	public CarburetorBlock(Properties properties) {
		super(properties, PortKind.INTAKE);
	}

	@Override
	public Class<CarburetorBlockEntity> getBlockEntityClass() {
		return CarburetorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CarburetorBlockEntity> getBlockEntityType() {
		return CEBlockEntities.CARBURETOR.get();
	}

	@Override
	protected net.minecraft.world.phys.shapes.VoxelShape body() {
		return PartShapes.CARBURETOR_BODY;
	}
}
