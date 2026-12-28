package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The text of the Benchtop Designer's editor. Part of {@link CELang}, which registers it. */
final class CEDesignerLang {

	private CEDesignerLang() {
	}

	static void register() {
		raw("designer.empty", "Nothing stands on the designer");
		raw("designer.this_design", "This design");
		raw("designer.not_empty", "Clear the designer before loading onto it");
		raw("designer.load_what", "Hold a recorded Blueprint or a Packed Engine to load it");
		raw("designer.record_what", "Hold a Blueprint to record the engine into");
		raw("designer.missing", "You are missing what this takes:");
		raw("designer.printed", "Printed an Engine Plan");
		raw("designer.assembled", "Built the pack from its plan");
		raw("designer.dismantled", "Took the engine apart");
		raw("viewer.packing",
			"A Benchtop Designer packs an engine into a pack casing, or prints it as an Engine Plan for a sheet of paper. A Deployer holding the plan to a casing of its size starts the engine; Deployers holding the parts it asks for finish it. Parts must be new.");
		raw("plan.blank", "Holds no design");
		raw("plan.holds", "%1$s size engine, %2$s parts and a casing");
		raw("plan.more", "  and %1$s more kinds");
		raw("assembly.next", "Next: %1$s");
		raw("assembly.fitted", "%1$s of %2$s parts fitted");
		raw("designer.none_left", "You have no more %1$s");
		raw("designer.undo.missing", "To take that back you would have to give back:");
		raw("designer.undo.free", "That was done in creative mode, so only a creative player can take it back");
		raw("designer.link.no_belt", "No belt can run between those two shafts");
		raw("designer.link.no_chain", "No chain can run that way");
		raw("designer.link.short", "That loop takes %1$s x %2$s");
		status();
		screen();
		dynoAndRun();
		wear();
		CEPackLang.register();
	}

	/** The parts that want servicing in the wear mode, short enough for the line under the view. */
	private static void wear() {
		raw("designer.screen.worn", "Worn parts");
		raw("designer.wear.worn", "%1$s %2$s%% worn");
		raw("designer.wear.worn.many", "%1$s x %2$s, up to %3$s%% worn");
		raw("designer.wear.many", "%1$s x %2$s");
		raw("designer.wear.use_kit", "%1$s: use a Service Kit");
		raw("designer.wear.fit_new", "%1$s: fit a new one");
		raw("designer.wear.more", "And %1$s more kinds");
		raw("designer.wear.piston", "Piston");
		raw("designer.wear.rod", "Connecting rod");
		raw("designer.wear.gasket", "Gasket");
		raw("designer.wear.plug", "Spark plug");
		raw("designer.wear.plasma", "Plasma system");
		raw("designer.wear.seals", "Apex seals");
		raw("designer.wear.turbo", "Turbocharger");
		raw("designer.wear.battery", "Battery");
		raw("designer.wear.rod_thrown", "Rod thrown");
		raw("designer.wear.piston_seized", "Piston seized");
		raw("designer.wear.head_broken", "Head broken");
		raw("designer.wear.head_warped", "Head warped");
		raw("designer.wear.gasket_blown", "Gasket blown");
		raw("designer.wear.seals_failed", "Apex seals failed");
		raw("designer.wear.turbo_failed", "Turbocharger failed");
		raw("designer.wear.turbo_leaking", "Turbo seal leaking");
	}

	private static void dynoAndRun() {
		raw("designer.screen.mode.build", "Build");
		raw("designer.screen.mode.build.tip", "Work on the design");
		raw("designer.screen.mode.dyno", "Dyno");
		raw("designer.screen.mode.dyno.tip", "Its torque and power curves, and every size side by side");
		raw("designer.screen.mode.run", "Run");
		raw("designer.screen.mode.run.tip", "Try it: a throttle, a load, and how it sounds. Nothing is used up");
		raw("designer.screen.pin", "Pin");
		raw("designer.screen.tip.pin", "Keep this curve on the graph to compare the next with; click again to let it go");
		REGISTRATE.addRawLang("tag.item.create_engines.draft_parts", "Draft Parts");
		raw("designer.screen.draft", "Draft");
		raw("designer.screen.tip.draft", "Design with parts you do not have. They cost nothing, and nothing built of them can be taken out");
		raw("designer.screen.tip.draft.not_empty", "Clear the designer to start a draft");
		raw("designer.screen.tip.draft.leave", "Leave the draft");
		raw("designer.screen.tip.draft.buy_first", "Buy its parts, or clear it, to leave the draft");
		raw("designer.screen.buy", "Buy");
		raw("designer.screen.tip.buy",
			"Pay for its parts from the stash and your pockets and make it real. Fuel and other contents are not kept");
		raw("designer.screen.bag", "Bag");
		raw("designer.screen.tip.bag", "Your own inventory, to take a blueprint or a plan from");
		raw("designer.screen.search", "Search parts");
		raw("designer.screen.tip.pack.draft", "A draft cannot be packed: buy its parts first");
		raw("designer.draft.not_empty", "Clear the designer to start a draft");
		raw("designer.draft.no_pack", "A draft cannot be packed: buy its parts first");
		raw("designer.draft.bought", "Parts bought: the design is real");
		raw("designer.screen.flat_out", "Flat out");
		raw("designer.screen.tip.flat_out", "Worked flat out its block settles at %1$s and it keeps %2$s%% of its power");
		raw("designer.screen.tip.flat_out.cool", "Radiators in the design give it more back");
		raw("designer.dyno.torque", "Torque");
		raw("designer.dyno.power", "Power");
		raw("designer.dyno.held", "Flat out");
		raw("designer.dyno.rpm", "%1$s RPM");
		raw("designer.dyno.now", "Now: %1$s/RPM, %2$s SU");
		raw("designer.dyno.pinned", "Pinned: %1$s/RPM, %2$s SU");
		raw("designer.dyno.running", "Running the engine...");
		raw("designer.dyno.nothing", "Build an engine and pour fuel into a head to see its curves");
		raw("designer.run.throttle", "Throttle");
		raw("designer.run.load", "Load");
		raw("designer.run.needs", "Needs one engine with fuel in a head");
		raw("designer.run.starting", "Starting...");
		raw("designer.run.turning", "%1$s RPM, %2$s");
		raw("designer.run.stalled", "Stalled: open the throttle or ease the load");
	}

	/** Why what stands on the designer would not pack, short enough for the panel. */
	private static void status() {
		raw("designer.status.none", "Ready to pack");
		raw("designer.status.no_engine", "No working engine yet");
		raw("designer.status.several_engines", "More than one engine: pack each alone");
		raw("designer.status.coupled_lines", "Two crank lines are coupled: pack each alone");
		raw("designer.status.refused_blocks", "The marked blocks cannot be packed");
		raw("designer.status.loose_blocks", "The marked blocks belong to no engine");
	}

	private static void screen() {
		raw("designer.screen.layer", "Working on layer %1$s");
		raw("designer.screen.all_layers", "All layers");
		raw("designer.screen.layer_down", "Layer down");
		raw("designer.screen.layer_up", "Layer up");
		raw("designer.screen.undo", "Undo");
		raw("designer.screen.redo", "Redo");
		raw("designer.screen.frame", "Show all");
		raw("designer.screen.corner", "Next corner");
		raw("designer.screen.places", "Place %1$s");
		raw("designer.screen.turns", " (R turns it)");
		raw("designer.screen.row", "%1$s x %2$s, right click cancels");
		raw("designer.screen.blocked", "%1$s does not fit there");
		raw("designer.screen.link.start", "Click to start it here");
		raw("designer.screen.link.on", "Click to run it on to here");
		raw("designer.screen.link.close", "Click to close the loop");
		raw("designer.screen.link.back", "Click to take this one back");
		raw("designer.screen.click_loads", "Click to load this onto the designer");
		raw("designer.screen.more_dials", " (Tab: next)");
		raw("designer.screen.pack", "Pack");
		raw("designer.screen.load", "Load");
		raw("designer.screen.record", "Record");
		raw("designer.screen.clear", "Clear");
		raw("designer.screen.print", "Print");
		raw("designer.screen.empty", "Place parts on the floor of the grid");
		raw("designer.screen.too_big", "Too big to pack at this size");
		raw("designer.screen.faults", "%1$s, and %2$s more");
		raw("designer.screen.no_shaft", "No shaft leaves the build: it would turn nothing");
		raw("designer.screen.cylinders", "Cylinders");
		raw("designer.screen.casing", "Casing");
		raw("designer.screen.shaft", "Shaft");
		raw("designer.screen.none", "None");
		raw("designer.screen.torque", "Torque");
		raw("designer.screen.per_rpm", "%1$s/RPM");
		raw("designer.screen.power", "Power");
		raw("designer.screen.fuel", "Fuel");
		raw("designer.screen.per_minute", "%1$s mB/min");
		raw("designer.screen.firing", "Firing");
		raw("designer.screen.firing.even", "Even");
		raw("designer.screen.firing.uneven", "Uneven");
		raw("designer.screen.side.north", "North");
		raw("designer.screen.side.east", "East");
		raw("designer.screen.side.south", "South");
		raw("designer.screen.side.west", "West");
		raw("designer.screen.side.up", "Up");
		raw("designer.screen.side.down", "Down");
		raw("designer.screen.measuring", "Measuring the engine...");
		raw("designer.screen.no_fuel", "Pipe a fuel tank to the engine to see its figures");
		raw("designer.screen.no_power", "Makes no power: check its timing and feed");
		help();
		tips();
	}

	/** The card of controls behind the ? button: each row is what to press ({@code .key}) and what that does. */
	private static void help() {
		raw("designer.help.heading.building", "Building");
		control("place", "Left click", "Place or use what you hold");
		control("row", "Drag with it", "Lay a row or a column");
		control("take", "Right click", "Take a block");
		control("take_part", "Shift + right click", "Take a part out of it");
		control("pick", "Middle click", "Get more of that block");
		control("turn", "R", "Turn what you hold or point at");
		control("dial", "Ctrl + wheel", "Set a block's dial");
		control("next_dial", "Tab", "Move on to its next dial");
		control("undo", "Ctrl + Z / Y", "Undo and redo");
		raw("designer.help.heading.view", "View");
		control("look", "Empty drag, arrows", "Look around");
		control("look_held", "Alt or wheel drag", "Look around while holding");
		control("move", "Right drag, Shift + arrows", "Move the view");
		control("zoom", "Wheel, + / -", "Zoom");
		control("layer", "Shift + wheel", "Change layer");
		control("all", "F", "Show the whole build");
		control("corner", "C", "Look from the next corner");
		control("modes", "1 / 2 / 3", "Build, Dyno, Run");
	}

	private static void control(String row, String press, String does) {
		raw("designer.help." + row + ".key", press);
		raw("designer.help." + row, does);
	}

	private static void tips() {
		raw("designer.screen.tip.casing", "%1$s blocks, packed into %2$s");
		raw("designer.screen.tip.shaft", "The output shaft leaves to the %1$s");
		raw("designer.screen.tip.no_shaft", "No shaft reaches the edge of the build");
		raw("designer.screen.tip.torque", "Most torque: %1$s SU per RPM at %2$s RPM");
		raw("designer.screen.tip.power", "Most power: %1$s SU at %2$s RPM");
		raw("designer.screen.tip.fuel", "Burns %1$s mB of fuel a minute making it");
		raw("designer.screen.tip.firing.even", "Fires evenly, every %1$s of the crank");
		raw("designer.screen.tip.firing.uneven", "Fires unevenly, %1$s apart. Use a Timing Tool on the crank to even it out");
		raw("designer.screen.tip.pack", "Pack it. Takes one %1$s");
		raw("designer.screen.tip.pack.not", "Needs one working engine and nothing loose");
		raw("designer.screen.tip.print", "Print an Engine Plan of it. Takes one paper");
		raw("designer.screen.tip.load", "Hold a recorded Blueprint, an Engine Plan or a Packed Engine to lay it out here");
		raw("designer.screen.tip.record", "Hold a Blueprint to record the engine in it");
		raw("designer.screen.tip.undo", "Undo (Ctrl+Z)");
		raw("designer.screen.tip.redo", "Redo (Ctrl+Y)");
		raw("designer.screen.tip.layer_down", "A layer down (Page Down)");
		raw("designer.screen.tip.layer_up", "A layer up (Page Up)");
		raw("designer.screen.tip.layer", "Work on layer %1$s: hides the ones above, and blocks can stand on nothing");
		raw("designer.screen.tip.frame", "Bring the whole build into view (F)");
		raw("designer.screen.tip.corner", "Look from the next corner (C)");
		raw("designer.screen.tip.clear","Take everything off, back into the stash");
		raw("designer.screen.tip.clear.sure", "Click again to take everything off");
		raw("designer.screen.tip.stash", "The designer's stash: parts taken off the build come here, and packing pays from here first");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
