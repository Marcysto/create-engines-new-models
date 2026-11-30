package com.createengines.engine;

import java.util.function.DoubleConsumer;

import com.createengines.engine.sim.OilSupply;

/**
 * An engine's whole oil supply: the pans are its reserve and are drawn on first, and the head tanks top up what they
 * cannot give.
 */
final class PanFirstOilSupply implements OilSupply {

	private final OilSupply pans;
	private final OilSupply gallery;
	private final DoubleConsumer drawn;
	private double lubricity = 1;
	private boolean burnsOff;

	/** @param drawn told of every amount delivered, mB */
	PanFirstOilSupply(OilSupply pans, OilSupply gallery, DoubleConsumer drawn) {
		this.pans = pans;
		this.gallery = gallery;
		this.drawn = drawn;
	}

	@Override
	public double draw(double mb) {
		double fromPans = pans.draw(mb);
		double fromGallery = fromPans < mb ? gallery.draw(mb - fromPans) : 0;
		double total = fromPans + fromGallery;
		drawn.accept(total);
		if (total > 0) {
			lubricity = (fromPans * pans.lubricity() + fromGallery * gallery.lubricity()) / total;
			burnsOff = (fromPans <= 0 || pans.burnsOff()) && (fromGallery <= 0 || gallery.burnsOff());
		}
		return total;
	}

	@Override
	public double lubricity() {
		return lubricity;
	}

	@Override
	public boolean burnsOff() {
		return burnsOff;
	}
}
