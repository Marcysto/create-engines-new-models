package com.createengines.content.pack.designer;

import com.createengines.registry.CEMenus;
import com.createengines.registry.CEPackBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Benchtop Designer's screen, as the server knows it: the designer's stash, the player's inventory and the stack on the cursor, which
 * is what an edit of the build uses. The edits themselves come as {@link DesignerAction}s.
 */
public class BenchtopDesignerMenu extends AbstractContainerMenu {

	/**
	 * Where the slots sit on the smallest screen, from its corner: the player's inventory below the view, the designer's stash
	 * beside it. A bigger screen moves them ({@link #lay}).
	 */
	private static final int PLAYER_X = 8, STASH_X = 223, SLOTS_Y = 158;
	public static final int STASH_COLUMNS = 5;
	private static final int STASH = BenchtopDesignerBlockEntity.STASH_SLOTS;

	private final BenchtopDesignerBlockEntity designer;
	private final Inventory inventory;
	/** On the server: what this screen builds a draft with. */
	private final DesignerDraft draft = new DesignerDraft();
	/** On the client: the player's slots are under the draft's parts. */
	private boolean pocketsHidden;

	public BenchtopDesignerMenu(MenuType<?> type, int id, Inventory inventory, BenchtopDesignerBlockEntity designer) {
		super(type, id);
		this.designer = designer;
		this.inventory = inventory;
		for (int index = 0; index < STASH + 36; index++)
			addSlot(slotAt(index, PLAYER_X, STASH_X, SLOTS_Y, 54));
	}

	/** The slot with this number on the screen: the stash's first, then the player's inventory, its hotbar last. */
	private Slot slotAt(int index, int pocketsX, int stashX, int top, int stashLastRow) {
		if (index < STASH) {
			int row = index / STASH_COLUMNS;
			return new SlotItemHandler(designer.stash(), index, stashX + index % STASH_COLUMNS * 18,
				top + (row == 3 ? stashLastRow : row * 18));
		}
		int pocket = index - STASH;
		return pocket < 27 ? pocket(9 + pocket, pocketsX + pocket % 9 * 18, top + pocket / 9 * 18)
			: pocket(pocket - 27, pocketsX + (pocket - 27) * 18, top + 58);
	}

	/**
	 * On the client: moves the slots to where a screen of another size has them. A slot cannot be moved, so each is made anew
	 * under its old number.
	 */
	public void lay(int pocketsX, int stashX, int top, int stashLastRow) {
		for (int index = 0; index < slots.size(); index++) {
			Slot moved = slotAt(index, pocketsX, stashX, top, stashLastRow);
			moved.index = index;
			slots.set(index, moved);
		}
	}

	private Slot pocket(int slot, int x, int y) {
		return new Slot(inventory, slot, x, y) {
			@Override
			public boolean isActive() {
				return !pocketsHidden;
			}
		};
	}

	/** On the client: hides the player's slots, or shows them again. */
	public void hidePockets(boolean hidden) {
		pocketsHidden = hidden;
	}

	DesignerDraft draft() {
		return draft;
	}

	/** The client's copy, from the designer the server named. */
	public static BenchtopDesignerMenu client(MenuType<BenchtopDesignerMenu> type, int id, Inventory inventory, BlockPos pos) {
		BlockEntity found = inventory.player.level()
			.getBlockEntity(pos);
		if (!(found instanceof BenchtopDesignerBlockEntity designer))
			throw new IllegalStateException("No benchtop designer at " + pos);
		return new BenchtopDesignerMenu(type, id, inventory, designer);
	}

	/** The server's, for the player who opened the designer. */
	public static BenchtopDesignerMenu server(int id, Inventory inventory, BenchtopDesignerBlockEntity designer) {
		return new BenchtopDesignerMenu(CEMenus.BENCHTOP_DESIGNER.get(), id, inventory, designer);
	}

	public BenchtopDesignerBlockEntity designer() {
		return designer;
	}

	@Override
	public boolean stillValid(Player player) {
		BlockPos pos = designer.getBlockPos();
		return !designer.isRemoved() && player.level()
			.getBlockState(pos)
			.is(CEPackBlocks.BENCHTOP_DESIGNER.get())
			&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (designer.getLevel() != null && !designer.getLevel().isClientSide)
			designer.watch();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem())
			return ItemStack.EMPTY;
		ItemStack moving = slot.getItem();
		ItemStack before = moving.copy();
		int stash = BenchtopDesignerBlockEntity.STASH_SLOTS;
		boolean moved = index < stash ? moveItemStackTo(moving, stash, slots.size(), true)
			: moveItemStackTo(moving, 0, stash, false);
		if (!moved)
			return ItemStack.EMPTY;
		if (moving.isEmpty())
			slot.set(ItemStack.EMPTY);
		else
			slot.setChanged();
		return before;
	}
}
