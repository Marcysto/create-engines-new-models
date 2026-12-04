package com.createengines.engine.blueprint;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * The Maker's Plate's sixteen joined models are made of exactly {@link PlateOutline}'s boxes, so the outline the block gives
 * and the enamel the renderer lays always sit on the model, and the lone plate is the plate it always was.
 */
class PlateOutlineTest {

	private static final Path MODELS = Path.of("src/main/resources/assets/create_engines/models/block/maker_plate");

	private static List<String> modelBoxes(String file) throws IOException {
		List<String> out = new ArrayList<>();
		for (JsonElement element : JsonParser.parseString(Files.readString(MODELS.resolve(file)))
			.getAsJsonObject()
			.getAsJsonArray("elements")) {
			JsonArray from = element.getAsJsonObject()
				.getAsJsonArray("from");
			JsonArray to = element.getAsJsonObject()
				.getAsJsonArray("to");
			out.add(key(new float[] { from.get(0)
				.getAsFloat(), from.get(1)
				.getAsFloat(), from.get(2)
				.getAsFloat(), to.get(0)
				.getAsFloat(), to.get(1)
				.getAsFloat(), to.get(2)
				.getAsFloat() }));
		}
		out.sort(null);
		return out;
	}

	private static String key(float[] box) {
		StringBuilder out = new StringBuilder();
		for (float v : box)
			out.append(String.format(Locale.ROOT, "%.2f ", v));
		return out.toString();
	}

	private static List<String> outlineBoxes(int mask) {
		List<String> out = new ArrayList<>();
		out.add(key(PlateOutline.plate(mask)));
		PlateOutline.rims(mask)
			.forEach(box -> out.add(key(box)));
		PlateOutline.bolts(mask)
			.forEach(box -> out.add(key(box)));
		out.sort(null);
		return out;
	}

	@Test
	void everyJoinedModelIsMadeOfTheOutlinesBoxes() throws IOException {
		for (int mask = 0; mask < 16; mask++)
			assertEquals(outlineBoxes(mask), modelBoxes("c" + mask + ".json"), "model c" + mask);
	}

	@Test
	void theLonePlateIsThePlateItAlwaysWasAndTheItemShowsIt() throws IOException {
		assertEquals(modelBoxes("block.json"), modelBoxes("c0.json"));
		assertEquals(modelBoxes("item.json"), modelBoxes("c0.json"));
		// The outline a plate on its own has always had
		assertArrayEquals(new float[] { 2, 0, 3.5f, 14, 1.5f, 12.5f }, PlateOutline.outline(0));
		assertEquals(4, PlateOutline.rims(0)
			.size());
		assertEquals(4, PlateOutline.bolts(0)
			.size());
	}

	@Test
	void aJoinedSideRunsToTheBlockEdgeWithNoRimOrBolts() {
		// joined north and east
		int mask = 1 | 2;
		float[] plate = PlateOutline.plate(mask);
		assertEquals(0, plate[2]);
		assertEquals(16, plate[3]);
		assertEquals(2, PlateOutline.rims(mask)
			.size());
		// only the south-west corner keeps its bolt
		assertEquals(1, PlateOutline.bolts(mask)
			.size());
		assertTrue(PlateOutline.bolts(mask)
			.get(0)[0] < 8 && PlateOutline.bolts(mask)
				.get(0)[2] > 8);
		float[] all = PlateOutline.face(15);
		assertArrayEquals(new float[] { 0, PlateOutline.PLATE_TOP, 0, 16, PlateOutline.PLATE_TOP, 16 }, all);
		assertEquals(0, PlateOutline.rims(15)
			.size());
		assertEquals(0, PlateOutline.bolts(15)
			.size());
	}

	@Test
	void theOutlineCoversThePlateAndItsRimOnEverySetOfJoins() {
		for (int mask = 0; mask < 16; mask++) {
			float[] outline = PlateOutline.outline(mask);
			float[] plate = PlateOutline.plate(mask);
			assertEquals(plate[0], outline[0]);
			assertEquals(plate[2], outline[2]);
			assertEquals(plate[3], outline[3]);
			assertEquals(plate[5], outline[5]);
			assertEquals(PlateOutline.RIM_TOP, outline[4]);
			for (float[] rim : PlateOutline.rims(mask))
				assertTrue(rim[0] >= outline[0] && rim[3] <= outline[3] && rim[2] >= outline[2] && rim[5] <= outline[5],
					"rim inside the outline, mask " + mask);
		}
	}
}
