package com.hbm.port.block.bomb.multi;

import javax.annotation.Nullable;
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
 * Port of {@code com.hbm.tileentity.bomb.TileEntityBombMulti} (tile entity id 278,
 * {@code tileentity_bombmulti}): six slots, stack limit 1, the original component check
 * ({@link #isLoaded()}), the two payload readers ({@link #return2type()} /
 * {@link #return5type()}), the custom name key {@code name}, and no ticker (the original had none).
 *
 * <p>The original {@code ISidedInventory} exposed no automation slots
 * ({@code getAccessibleSlotsFromSide} returned an empty array and {@code isItemValidForSlot}
 * returned false). The port exposes no item-handler capability, exactly like {@code NukeBombEntity},
 * so automation stays locked out; {@link #canPlaceItem} returns true so the GUI can accept the six
 * components by hand.</p>
 *
 * <p>Deviations: the item list is written by {@link ContainerHelper} ({@code Items}/{@code Slot})
 * instead of the hand-rolled {@code items}/{@code slot} list; item stacks, their order and the
 * custom name are unchanged.</p>
 */
public class BombMultiEntity extends BlockEntity implements Container, MenuProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(BombMultiLogic.SLOTS, ItemStack.EMPTY);
    @Nullable
    private String customName;

    public BombMultiEntity(BlockPos pos, BlockState state) {
        super(BombMultiRegistration.BOMB_MULTI_ENTITY.get(), pos, state);
    }

    /** {@code isLoaded()}: TNT in slots 0, 1, 3 and 4. */
    public boolean isLoaded() {
        return BombMultiLogic.isLoaded(this);
    }

    /** {@code return2type()}: payload type of slot 2. */
    public int return2type() {
        return BombMultiLogic.payloadType(this, BombMultiLogic.PAYLOAD_SLOT_A);
    }

    /** {@code return5type()}: payload type of slot 5. */
    public int return5type() {
        return BombMultiLogic.payloadType(this, BombMultiLogic.PAYLOAD_SLOT_B);
    }

    /** {@code clearSlots()}. */
    public void clearSlots() {
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, ItemStack.EMPTY);
        this.setChanged();
    }

    @Nullable
    public String customName() {
        return this.customName;
    }

    /** {@code setCustomName(String name)}. */
    public void setCustomName(String name) {
        this.customName = name;
        this.setChanged();
    }

    /* ------------------------------------------------------------------ container */

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    /** {@code getInventoryStackLimit()}: 1 for every slot. */
    @Override
    public int getMaxStackSize() {
        return BombMultiLogic.STACK_LIMIT;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.clearSlots();
    }

    /* ------------------------------------------------------------------ menu */

    @Override
    public Component getDisplayName() {
        return this.customName != null && !this.customName.isEmpty()
                ? Component.literal(this.customName)
                : Component.translatable(BombMultiMenu.TITLE_KEY);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BombMultiMenu(id, inventory, this);
    }

    /* ------------------------------------------------------------------ nbt */

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        if (this.customName != null) tag.putString("name", this.customName);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.customName = tag.contains("name") ? tag.getString("name") : null;
    }
}
