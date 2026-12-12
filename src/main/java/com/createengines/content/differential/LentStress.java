package com.createengines.content.differential;

import net.minecraft.core.BlockPos;

/**
 * A load one block puts on another's kinetic network, on top of what that block asks itself. Every kinetic block has it
 * through {@code KineticLentStressMixin}; Create has no other way to load a network a block is not part of.
 */
public interface LentStress {

	/** Sets what {@code source} has on this block, stress per RPM; whether the total changed. */
	boolean createEngines$lend(BlockPos source, float load);

	/** What {@code source} has on, stress per RPM. */
	float createEngines$lent(BlockPos source);

	/** All that is lent to this block, stress per RPM. */
	float createEngines$lentTotal();

	/** The load, stress per RPM, that was on this block when it was saved; 0 once taken. */
	float createEngines$takeSaved();
}
