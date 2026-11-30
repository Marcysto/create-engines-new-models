package com.createengines.gametest;

import java.util.LinkedHashMap;
import java.util.Map;

import com.createengines.content.headphones.HeadphoneWear;
import com.createengines.registry.CEItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import top.theillusivec4.curios.api.CuriosApi;

/** The only GameTest class that names Curios' types, so the tests load without it. */
final class CompatCurios {

	private CompatCurios() {
	}

	static void judge(GameTestHelper helper) {
		Map<String, String> results = new LinkedHashMap<>();
		boolean slot = CuriosApi.getEntitySlots(EntityType.PLAYER, helper.getLevel())
			.containsKey("head");
		results.put("curios.slot", slot ? null
			: "a player has no Curios head slot unless another mod or pack gives them one");
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CuriosApi.getCuriosInventory(player)
			.ifPresent(inventory -> inventory.setEquippedCurio("head", 0, new ItemStack(CEItems.HEADPHONES.get())));
		boolean worn = HeadphoneWear.isWorn(player);
		results.put("curios.worn", worn ? null : "headphones put in a Curios head slot do not count as worn");
		player.setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
		results.put("curios.goggles-too", worn && HeadphoneWear.isWorn(player) && GogglesItem.isWearingGoggles(player) ? null
			: "goggles on the head and headphones in Curios do not both work");
		CompatChecks.settleAll(helper, results);
	}
}
