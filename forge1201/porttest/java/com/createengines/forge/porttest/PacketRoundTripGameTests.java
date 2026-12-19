package com.createengines.forge.porttest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.createengines.advancement.AdvancementSting;
import com.createengines.config.WearModeSync;
import com.createengines.content.blueprint.BlueprintImport;
import com.createengines.forge.shim.CustomPacketPayload;
import com.createengines.forge.shim.PayloadRegistrar;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Wave 3's check for the network: every payload the mod registers goes through the port's channel (its id, then its codec)
 * and comes back equal, with no byte left over, and goes the way the main build sends it. A payload added to the mod with no
 * sample here fails the test, so a new packet is never left untried on the port.
 */
@GameTestHolder("create_engines")
@PrefixGameTestTemplate(false)
public class PacketRoundTripGameTests {

	private record Sample(CustomPacketPayload payload, boolean toServer) {
	}

	private static List<Sample> samples() {
		List<Sample> out = new ArrayList<>();
		out.add(new Sample(new AdvancementSting.Payload(true), false));
		out.add(new Sample(new AdvancementSting.Payload(false), false));
		out.add(new Sample(new WearModeSync.Payload(true), false));
		out.add(new Sample(new WearModeSync.Payload(false), false));
		out.add(new Sample(new BlueprintImport.Payload(""), true));
		out.add(new Sample(new BlueprintImport.Payload("{\"parts\":[]} é中"), true));
		out.add(new Sample(new BlueprintImport.Payload("x".repeat(BlueprintImport.MAX_TEXT)), true));
		return out;
	}

	@GameTest(template = "port_empty")
	public static void everyPayloadRoundTripsThroughTheChannel(GameTestHelper helper) {
		helper.assertTrue(PayloadRegistrar.hasChannel(), "the mod's channel was made at setup");
		List<String> problems = new ArrayList<>();
		Set<ResourceLocation> tried = new HashSet<>();
		for (Sample sample : samples()) {
			ResourceLocation id = sample.payload()
				.type()
				.id();
			tried.add(id);
			if (!PayloadRegistrar.registered()
				.contains(id)) {
				problems.add(id + " is not registered");
				continue;
			}
			if (PayloadRegistrar.toServer(id) != sample.toServer())
				problems.add(id + " goes to the " + (PayloadRegistrar.toServer(id) ? "server" : "client") + ", not the other way");
			try {
				CustomPacketPayload back = PayloadRegistrar.roundTrip(sample.payload());
				if (!sample.payload()
					.equals(back))
					problems.add(id + " came back as " + back + ", not " + sample.payload());
			} catch (RuntimeException e) {
				problems.add(id + " threw " + e);
			}
		}
		for (ResourceLocation id : PayloadRegistrar.registered())
			if (!tried.contains(id))
				problems.add(id + " is registered but has no sample here");
		if (!problems.isEmpty())
			helper.fail(String.join("; ", problems));
		helper.succeed();
	}
}
