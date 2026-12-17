package com.hbm.port.item.simple4;

import com.hbm.port.item.miscitems.ToolboxItem;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code ItemLeadBox} (the containment box): a 20 slot (4 x 5) item inventory whose slots hold one item each,
 * stored in the {@code items} list of the stack NBT like the toolbox. Storage crates cannot go inside. The menu uses
 * the original layout (slots at 43/18, player inventory at 104, hotbar at 162, 176 x 186) and refuses to move the
 * box that is currently open.
 *
 * <p>Deviation: the original box also added the radiation of its contents to its own hazard; the port has no
 * container radiation transformer for the toolbox either, so the box is not radioactive.</p>
 */
public final class ContainmentBox {
    public static final int SLOTS = 20;

    private ContainmentBox() { }

    /**
     * Crates are {@code ItemBlockStorageCrate} in the original; the port has two such item classes, one for the
     * iron/desh/tungsten crates and one for the steel crate, both package private.
     */
    static boolean isStorageCrate(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem)) return false;
        String name = stack.getItem().getClass().getSimpleName();
        return name.equals("StorageCrateItem") || name.equals("SteelCrateItem");
    }

    public static final class Box extends Item {
        public Box() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                        (id, inv, p) -> new Menu(id, inv, new Inventory(p, p.getItemInHand(hand))),
                        Component.translatable("container.leadBox")), buf -> buf.writeBoolean(hand == InteractionHand.OFF_HAND));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /** {@code InventoryLeadBox}: live view of the box NBT, one item per slot. */
    public static final class Inventory implements Container {
        public final Player player;
        public final ItemStack target;
        public final ItemStack[] slots = new ItemStack[SLOTS];

        public Inventory(Player player, ItemStack box) {
            this.player = player;
            this.target = box;
            Arrays.fill(this.slots, ItemStack.EMPTY);
            ItemStack[] fromNbt = ToolboxItem.readStacks(box, SLOTS);
            if (fromNbt != null) System.arraycopy(fromNbt, 0, this.slots, 0, SLOTS);
        }

        public boolean hasCustomName() {
            return this.target.hasCustomHoverName();
        }

        @Override public int getContainerSize() { return SLOTS; }
        @Override public boolean isEmpty() { return Arrays.stream(this.slots).allMatch(ItemStack::isEmpty); }
        @Override public ItemStack getItem(int slot) { return this.slots[slot]; }
        @Override public int getMaxStackSize() { return 1; }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack stack = this.slots[slot];
            if (stack.isEmpty()) return ItemStack.EMPTY;
            if (amount >= stack.getCount()) {
                this.slots[slot] = ItemStack.EMPTY;
                this.setChanged();
                return stack;
            }
            ItemStack result = stack.split(amount);
            this.setChanged();
            return result;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack stack = this.slots[slot];
            this.slots[slot] = ItemStack.EMPTY;
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (!stack.isEmpty() && stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
            this.slots[slot] = stack;
            this.setChanged();
        }

        @Override
        public void setChanged() {
            for (int i = 0; i < this.slots.length; i++) {
                if (!this.slots[i].isEmpty() && this.slots[i].getCount() <= 0) this.slots[i] = ItemStack.EMPTY;
            }
            CompoundTag tag = this.target.getOrCreateTag();
            tag.put(ToolboxItem.ITEMS_KEY, ToolboxItem.makeItemsList(this.slots));
        }

        @Override public boolean stillValid(Player player) { return true; }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return !isStorageCrate(stack);
        }

        @Override
        public void clearContent() {
            Arrays.fill(this.slots, ItemStack.EMPTY);
            this.setChanged();
        }
    }

    public static final class Menu extends AbstractContainerMenu {
        private final Inventory box;

        public Menu(int id, net.minecraft.world.entity.player.Inventory inv, Inventory box) {
            super(SimpleItems4.CONTAINMENT_MENU.get(), id);
            this.box = box;
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 5; j++) {
                    int index = j + i * 5;
                    this.addSlot(new Slot(box, index, 43 + j * 18, 18 + i * 18) {
                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return box.canPlaceItem(index, stack);
                        }

                        @Override
                        public int getMaxStackSize() {
                            return 1;
                        }
                    });
                }
            }
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 9; j++) {
                    this.addSlot(new Slot(inv, j + i * 9 + 9, 8 + j * 18, 104 + i * 18));
                }
            }
            for (int i = 0; i < 9; i++) {
                this.addSlot(new Slot(inv, i, 8 + i * 18, 162));
            }
        }

        public Menu(int id, net.minecraft.world.entity.player.Inventory inv, FriendlyByteBuf buf) {
            this(id, inv, new Inventory(inv.player, buf.readBoolean() ? inv.player.getOffhandItem() : inv.player.getMainHandItem()));
        }

        public Inventory inventory() { return this.box; }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = this.slots.get(index);
            if (!slot.hasItem()) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem();
            ItemStack copy = stack.copy();
            if (index < SLOTS) {
                if (!this.moveItemStackTo(stack, SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (isStorageCrate(stack) || !this.moveItemStackTo(stack, 0, SLOTS, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            slot.onTake(player, stack);
            return copy;
        }

        /** The box that is currently open cannot be moved around or swapped out of the hotbar. */
        @Override
        public void clicked(int slotId, int button, ClickType clickType, Player player) {
            if (clickType == ClickType.SWAP && button == player.getInventory().selected) return;
            if (slotId == player.getInventory().selected + SLOTS + 27) return;
            super.clicked(slotId, button, clickType, player);
        }

        @Override
        public boolean stillValid(Player player) {
            return this.box.stillValid(player);
        }
    }
}
