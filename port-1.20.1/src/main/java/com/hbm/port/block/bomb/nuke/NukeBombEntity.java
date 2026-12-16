package com.hbm.port.block.bomb.nuke;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityNukeGadget}, {@code TileEntityNukeBoy}, {@code TileEntityNukeMan} and
 * {@code TileEntityNukeMike}: one class with the original per-bomb slot count and stack limit, the
 * original component checks in {@link NukeBombLogic}, the original "empty sided inventory"
 * behaviour (the 1.7.10 tile entity was an {@code ISidedInventory} whose
 * {@code getAccessibleSlotsFromSide} returned an empty array and whose
 * {@code isItemValidForSlot} returned false, so automation could neither read nor write it) and the
 * original custom name key {@code name}.
 *
 * <p>Deviations: the item list is written by {@link ContainerHelper} ({@code Items}/{@code Slot})
 * instead of the hand-rolled 1.7.10 {@code items}/{@code slot} list; item stacks, their order and
 * the custom name are unchanged. No ticker exists in the original and none is added.</p>
 */
public class NukeBombEntity extends BlockEntity implements Container, MenuProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    private final NonNullList<ItemStack> items;
    private final NukeBombKind kind;
    private String customName;

    public NukeBombEntity(BlockPos pos, BlockState state) {
        super(NukeBombRegistration.entityType(kindOf(state)), pos, state);
        this.kind = kindOf(state);
        this.items = NonNullList.withSize(this.kind.slots(), ItemStack.EMPTY);
    }

    private static NukeBombKind kindOf(BlockState state) {
        return state.getBlock() instanceof NukeBombBlock block ? block.kind() : NukeBombKind.GADGET;
    }

    public NukeBombKind kind() { return this.kind; }

    /** {@code TileEntityNukeGadget.isReady} and friends. */
    public boolean isReady() { return NukeBombLogic.isReady(this.kind, this); }

    /** {@code TileEntityNukeMike.isFilled}; false for the three bombs that had no such check. */
    public boolean isFilled() { return this.kind == NukeBombKind.MIKE && NukeBombLogic.isFilled(this); }

    /** {@code exp1()}..{@code exp4()}, indexed by slot. */
    public boolean lens(int socket) { return NukeBombLogic.lens(this.kind, this, socket); }

    /** {@code clearSlots}. */
    public void clearSlots() {
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
        this.setChanged();
    }

    public String customName() { return this.customName; }
    public void setCustomName(String name) { this.customName = name; this.setChanged(); }

    /* ------------------------------------------------------------------ container */

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    /** {@code getInventoryStackLimit}: 1 for gadget/man/mike, 64 for Little Boy. */
    @Override public int getMaxStackSize() { return this.kind.stackLimit(); }

    /**
     * The GUI must accept components. 1.20.1 routes slot validation through
     * {@code Container.canPlaceItem}, while 1.7.10 kept {@code isItemValidForSlot} for hoppers only;
     * automation stays locked out because the port exposes no item handler capability.
     */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return true; }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.clearSlots(); }

    /* ------------------------------------------------------------------ menu */

    @Override public Component getDisplayName() {
        return this.customName != null && !this.customName.isEmpty()
                ? Component.literal(this.customName)
                : Component.translatable(this.kind.titleKey());
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new NukeBombMenu(id, inventory, this, this.kind);
    }

    /* ------------------------------------------------------------------ nbt */

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        if (this.customName != null) tag.putString("name", this.customName);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.customName = tag.contains("name") ? tag.getString("name") : null;
    }
}
