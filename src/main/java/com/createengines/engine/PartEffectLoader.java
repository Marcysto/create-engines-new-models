package com.createengines.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.createengines.CreateEngines;
import com.createengines.engine.sim.PartEffects;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Reads {@code data/create_engines/part_effects/<part>.json} on every data reload and hands the result to
 * {@link PartEffects}. The mod ships every part's file with the built-in values, so a pack overrides one by providing the same
 * path. A file that is broken is logged and that part keeps the built-in values; nothing here can stop a world loading.
 * Engines already built keep what they were built with until they next rebuild.
 */
public final class PartEffectLoader extends SimpleJsonResourceReloadListener {

	private static final Gson GSON = new Gson();

	private PartEffectLoader() {
		super(GSON, "part_effects");
	}

	public static void onAddListeners(AddReloadListenerEvent event) {
		event.addListener(new PartEffectLoader());
	}

	/** The parts this version knows, for saying so when a file is for none of them. */
	private static final String KNOWN = Arrays.stream(PartEffects.Part.values())
		.map(PartEffects.Part::fileName)
		.collect(Collectors.joining(", "));

	private static volatile List<String> report = List.of();

	/** What the last data reload made of each {@code part_effects} file, one line apiece, for {@code /ce parts}. */
	public static List<String> lastReport() {
		return report;
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
		Map<PartEffects.Part, PartEffects.Effect> found = new EnumMap<>(PartEffects.Part.class);
		Map<String, PartEffects.Effect> own = new HashMap<>();
		List<String> lines = new ArrayList<>();
		for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
			ResourceLocation id = file.getKey();
			if (!id.getNamespace()
				.equals(CreateEngines.MOD_ID)) {
				// A part of a pack's or an addon's own, named by a block through the part_effect data map
				try {
					own.put(id.toString(), parse(file.getValue()));
					lines.add("part_effects/" + id + ".json: used (a part of its own)");
				} catch (RuntimeException e) {
					CreateEngines.LOGGER.warn("part_effects of {} was not used, so a block that names it has no effect: {}", id, e.getMessage());
					lines.add("part_effects/" + id + ".json: NOT used, a block that names it has no effect: " + e.getMessage());
				}
				continue;
			}
			PartEffects.Part part = partNamed(id.getPath());
			if (part == null) {
				CreateEngines.LOGGER.warn("part_effects/{}.json is not a part this version knows ({})", id.getPath(), KNOWN);
				lines.add("part_effects/" + id.getPath() + ".json: ignored, not a part this version knows (" + KNOWN + ")");
				continue;
			}
			try {
				found.put(part, parse(file.getValue()));
				lines.add("part_effects/" + id.getPath() + ".json: used");
			} catch (RuntimeException e) {
				CreateEngines.LOGGER.warn("part_effects/{}.json was not used, so the built-in {} stays: {}", id.getPath(),
					part.fileName(), e.getMessage());
				lines.add("part_effects/" + id.getPath() + ".json: NOT used, the built-in " + part.fileName() + " stays: " + e.getMessage());
			}
		}
		PartEffects.set(found, own);
		lines.sort(null);
		report = List.copyOf(lines);
	}

	private static PartEffects.Part partNamed(String name) {
		for (PartEffects.Part part : PartEffects.Part.values())
			if (part.fileName()
				.equals(name))
				return part;
		return null;
	}

	/** One file's contents as an effect; throws {@link IllegalArgumentException} (or a JSON error) when it is not one. */
	public static PartEffects.Effect parse(JsonElement json) {
		if (!json.isJsonObject())
			throw new IllegalArgumentException("a part effect file is a JSON object");
		return PartEffects.parse(numbers(json.getAsJsonObject()));
	}

	/** Every key of a file whose values are all numbers; throws {@link IllegalArgumentException} where one is not. */
	static Map<String, Double> numbers(JsonObject object) {
		Map<String, Double> values = new HashMap<>();
		for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
			JsonElement value = entry.getValue();
			if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
				.isNumber())
				throw new IllegalArgumentException("\"" + entry.getKey() + "\" must be a number");
			values.put(entry.getKey(), value.getAsDouble());
		}
		return values;
	}
}
