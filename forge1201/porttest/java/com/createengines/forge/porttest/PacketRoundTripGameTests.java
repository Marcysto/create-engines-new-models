package com.createengines.forge.porttest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.createengines.advancement.AdvancementSting;
import com.createengines.config.WearModeSync;
import com.createengines.content.blueprint.BlueprintImport;
import com.createengines.content.pack.designer.DesignerAction;
import com.createengines.content.pack.designer.DesignerTrialState;
import com.createengines.forge.shim.CustomPacketPayload;
import com.createengines.forge.shim.DataMapSync;
import com.createengines.forge.shim.DataMapType;
import com.createengines.forge.shim.PayloadRegistrar;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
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
		for (DataMapType<?, ?> type : DataMapType.synced())
			out.add(new Sample(DataMapSync.payload(type), false));
		out.add(new Sample(new BlueprintImport.Payload(""), true));
		out.add(new Sample(new BlueprintImport.Payload("{\"parts\":[]} é中"), true));
		out.add(new Sample(new BlueprintImport.Payload("x".repeat(BlueprintImport.MAX_TEXT)), true));
		out.add(new Sample(DesignerAction.button(3, DesignerAction.SIZE, 2), true));
		out.add(new Sample(
			new DesignerAction(1, DesignerAction.PRINT, 0, new BlockPos(15, 9, -3), 5, 0.25f, 1, 0.5f, -179.5f, 90, new BlockPos(2, 0, 7)),
			true));
		CompoundTag engine = new CompoundTag();
		engine.putFloat("rpm", 1200);
		out.add(new Sample(new DesignerTrialState(3, 64.5f, engine), false));
		out.add(new Sample(new DesignerTrialState(3, 0, new CompoundTag()), false));
		return out;
	}

	/** A client of a dedicated server has only what it is sent: each synced map, read back from its own payload, still says the same. */
	@GameTest(template = "port_empty")
	public static void aSentDataMapSaysTheSame(GameTestHelper helper) {
		List<String> sent = new ArrayList<>();
		for (DataMapType<?, ?> type : DataMapType.synced()) {
			DataMapSync.Payload payload = (DataMapSync.Payload) PayloadRegistrar.roundTrip(DataMapSync.payload(type));
			CompoundTag before = type.write();
			if (before.getCompound("ids")
				.isEmpty() && before.getCompound("tags")
					.isEmpty())
				helper.fail(type.id() + " has nothing to send");
			type.receive(payload.entries());
			if (!type.write()
				.equals(before))
				helper.fail(type.id() + " says something else once received: " + type.write());
			sent.add(type.id()
				.getPath());
		}
		if (!sent.containsAll(List.of("fuel", "pack_figures")))
			helper.fail("Sent only " + sent);
		helper.succeed();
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
