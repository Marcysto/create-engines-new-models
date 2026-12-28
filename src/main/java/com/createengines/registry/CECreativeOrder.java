package com.createengines.registry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The order the creative tab lists items in: grouped by what they are for, not by the order they were registered in.
 * An item with no place here (a new one) goes after every listed one in registration order, so it is never lost, and a
 * game test fails until it is given a place. Each section is drawn under its own header ({@link CreativeSectionLayout}).
 */
public final class CECreativeOrder {

	/** One titled block of the tab. The key names its title, {@code itemGroup.create_engines.section.<key>}. */
	public record Section(String key, List<String> items) {
	}

	/** Registry paths, section by section, each drawn under its own header in the tab. */
	private static final List<Section> SECTIONS = List.of(
		// The engine: crank, cylinders, heads, cams, flywheels
		section("engine",
		"crankshaft", "crank_throw", "light_crank_throw", "heavy_crank_throw", "balanced_crank_throw", "cylinder", "precision_cylinder",
		"ported_cylinder", "precision_ported_cylinder", "cylinder_head", "precision_cylinder_head", "rotor_housing", "cam_lobe", "camshaft", "cast_flywheel",
		"dual_mass_flywheel"),

		// Parts fitted into it
		section("parts",
		"piston", "forged_piston", "low_compression_piston", "high_compression_piston", "piston_ring", "connecting_rod", "split_pin",
		"light_connecting_rod", "heavy_connecting_rod", "rotor", "lightweight_rotor", "low_compression_rotor",
		"high_compression_rotor", "precision_rotor", "apex_seals", "stock_gasket", "rubber_gasket", "cardboard_gasket",
		"copper_gasket", "spark_plug", "ignition_coil", "plasma_injection_system", "fuel_injector", "precision_injector", "injector_assist",
		"butterfly_valve", "brake_rocker"),

		// Casings
		section("casings",
		"engine_casing", "engine_cased_shaft", "engine_cased_cogwheel", "engine_cased_large_cogwheel",
		"engine_louvred_casing", "engine_louvred_cased_shaft", "engine_louvred_cased_cogwheel",
		"engine_louvred_cased_large_cogwheel", "engine_riveted_casing", "engine_riveted_cased_shaft",
		"engine_riveted_cased_cogwheel", "engine_riveted_cased_large_cogwheel", "engine_window_casing",
		"engine_window_cased_shaft", "engine_window_cased_cogwheel", "engine_window_cased_large_cogwheel"),

		// Air through the engine and the heat out of it: intake, forced induction, exhaust, brakes, cooling, oil
		section("airflow",
		"air_intake", "air_filter", "intake_manifold", "hi_flow_intake_manifold", "throttle", "maf_sensor", "carburetor", "turbocharger",
		"variable_turbocharger",
		"supercharger", "variable_supercharger", "intercooler",
		"exhaust_manifold", "hi_flow_exhaust_manifold", "exhaust_outlet", "muffler", "soot_trap", "rain_cap", "flare_stack",
		"compression_brake", "exhaust_brake",
		"radiator", "heat_exchanger", "sump", "oil_filter"),

		// Fuel: containers, the refinery, nitrous, the buckets
		section("fuel",
		"jerry_can", "reboiler", "column_section", "catalyst_section", "condenser", "compression_condenser", "nitrous_vaporiser",
		"compost_cake", "nitre", "soot",
		"gasoline_bucket", "diesel_bucket", "kerosene_bucket", "ethanol_bucket", "methanol_bucket",
		"plant_oil_bucket", "glycerin_bucket", "sugar_mash_bucket", "nitre_solution_bucket", "nitrous_oxide_bucket", "wood_liquor_bucket",
		"engine_oil_bucket", "used_oil_bucket", "coolant_bucket"),

		// Power out, control, instruments, building and service
		section("tools",
		"starter", "heavy_starter", "governor", "variable_governor", "transmission", "differential", "torsen_differential", "center_differential", "summing_differential", "alternator", "dyno", "black_box",
		"timing_tool", "headphones",
		"dry_cell", "battery", "large_battery",
		"blueprint", "framed_blueprint", "bank_builder", "maker_plate", "service_kit", "creative_service_kit", "benchtop_designer",
		"half_pack_casing", "quarter_pack_casing", "eighth_pack_casing", "engine_plan", "engine_assembly", "packed_engine"));

	/** The section of an item with no place: it has a header of its own, after every other. */
	public static final String OTHER = "other";

	private static final List<String> ORDER = SECTIONS.stream()
		.flatMap(section -> section.items()
			.stream())
		.toList();

	private static final Map<String, Integer> RANK = new HashMap<>();

	static {
		for (int i = 0; i < ORDER.size(); i++)
			RANK.put(ORDER.get(i), i);
	}

	private CECreativeOrder() {
	}

	private static Section section(String key, String... items) {
		return new Section(key, List.of(items));
	}

	/** Every section, in the order the tab draws them; {@link #OTHER} is not among them. */
	public static List<Section> sections() {
		return SECTIONS;
	}

	/** Which section a registry path is in, as an index into {@link #sections()}, or one past the last for {@link #OTHER}. */
	public static int sectionOf(String path) {
		for (int i = 0; i < SECTIONS.size(); i++)
			if (SECTIONS.get(i)
				.items()
				.contains(path))
				return i;
		return SECTIONS.size();
	}

	/** The title key of the section at this index, as {@link #sectionOf} numbers them. */
	public static String titleKey(int section) {
		return "itemGroup.create_engines.section." + (section < SECTIONS.size() ? SECTIONS.get(section)
			.key() : OTHER);
	}

	/** The place of a registry path in the tab, or past every listed one if it has none. */
	public static int rank(String path) {
		return RANK.getOrDefault(path, ORDER.size());
	}

	public static boolean isPlaced(String path) {
		return RANK.containsKey(path);
	}

	static List<String> order() {
		return ORDER;
	}
}
