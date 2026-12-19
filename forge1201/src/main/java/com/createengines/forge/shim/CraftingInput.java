package com.createengines.forge.shim;

import java.util.List;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;

/**
 * 1.21's {@code CraftingInput}, a crafting grid with no menu, as the GameTests make one: 1.20.1 matches a crafting recipe
 * against a {@link CraftingContainer}, and its own one needs a menu to tell of every change.
 */
public final class CraftingInput implements CraftingContainer {

	private final int width;
	private final int height;
	private final NonNullList<ItemStack> items;

	private CraftingInput(int width, int height, List<ItemStack> stacks) {
		if (stacks.size() != width * height)
			throw new IllegalArgumentException(stacks.size() + " stacks for a " + width + " by " + height + " grid");
		this.width = width;
		this.height = height;
		this.items = NonNullList.withSize(stacks.size(), ItemStack.EMPTY);
		for (int i = 0; i < stacks.size(); i++)
			items.set(i, stacks.get(i));
	}

	public static CraftingInput of(int width, int height, List<ItemStack> stacks) {
		return new CraftingInput(width, height, stacks);
	}

	@Override
	public int getWidth() {
		return width;
	}

	@Override
	public int getHeight() {
		return height;
	}

	@Override
	public List<ItemStack> getItems() {
		return List.copyOf(items);
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public boolean isEmpty() {
		return items.stream()
			.allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		return ContainerHelper.removeItem(items, slot, amount);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
	}

	@Override
	public void setChanged() {
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		items.clear();
	}

	@Override
	public void fillStackedContents(StackedContents contents) {
		for (ItemStack stack : items)
			contents.accountSimpleStack(stack);
	}
}
