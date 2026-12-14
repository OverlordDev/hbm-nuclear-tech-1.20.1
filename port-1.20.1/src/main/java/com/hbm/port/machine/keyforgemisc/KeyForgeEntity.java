package com.hbm.port.machine.keyforgemisc;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineKeyForge}.
 *
 * <p>The locksmith table has three slots and no power. Slot 0 is the source key, slot 1 receives
 * its pin code every tick and slot 2 is randomised to a fresh code in {@code [100, 1000)}. Only
 * items that are {@link ItemKeyPin} with {@code canTransfer()} participate; the fake key is
 * therefore inert, exactly like the original {@code ItemKeyPin.canTransfer()} check.</p>
 *
 * <p>The original side map is kept: down exposes slot 1, up exposes slot 0 and all four
 * horizontals expose slot 2. Nothing can be inserted by automation ({@code isItemValidForSlot}
 * returns false) but everything can be extracted, and the player can still place items through the
 * GUI. The original container title is {@code container.keyForge} and the optional custom name is
 * saved under {@code name}; the three slots live under {@code items} with the {@code slot} byte,
 * the same keys as {@code TileEntityMachineKeyForge}.</p>
 */
public class KeyForgeEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int SLOT_COUNT = 3;
    public static final int SLOT_SOURCE = 0;
    public static final int SLOT_TARGET = 1;
    public static final int SLOT_RANDOM = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    @Nullable private String customName;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    public KeyForgeEntity(BlockPos pos, BlockState state) {
        super(KeyForgeMiscRegistration.MACHINE_KEYFORGE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, KeyForgeEntity entity) {
        entity.tick();
    }

    /** {@code TileEntityMachineKeyForge.updateEntity}, server branch, in the original order. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        ItemStack source = this.items.get(SLOT_SOURCE);
        ItemStack target = this.items.get(SLOT_TARGET);
        if (source.getItem() instanceof ItemKeyPin sourceKey && target.getItem() instanceof ItemKeyPin targetKey
                && sourceKey.canTransfer() && targetKey.canTransfer()) {
            ItemKeyPin.setPins(target, ItemKeyPin.getPins(source));
            this.setChanged();
        }

        ItemStack random = this.items.get(SLOT_RANDOM);
        if (random.getItem() instanceof ItemKeyPin randomKey && randomKey.canTransfer()) {
            ItemKeyPin.setPins(random, this.level.random.nextInt(900) + 100);
            this.setChanged();
        }
    }

    /** The original {@code getInventoryName} title, with the optional custom name. */
    @Override public Component getDisplayName() {
        return this.customName != null && !this.customName.isEmpty()
                ? Component.literal(this.customName) : Component.translatable("container.keyForge");
    }

    public void setCustomName(@Nullable String name) {
        this.customName = name;
        this.setChanged();
    }

    @Nullable public String getCustomName() { return this.customName; }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new KeyForgeMenu(id, inventory, this);
    }

    @Override public int getContainerSize() { return SLOT_COUNT; }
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

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    /** {@code isItemValidForSlot} always returns false in the original. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) return new int[] { SLOT_TARGET };
        if (side == Direction.UP) return new int[] { SLOT_SOURCE };
        return new int[] { SLOT_RANDOM };
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 0xFF;
            if (slot < SLOT_COUNT) this.items.set(slot, ItemStack.of(entry));
        }
        this.customName = tag.contains("name", Tag.TAG_STRING) ? tag.getString("name") : null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (this.items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            this.items.get(i).save(entry);
            list.add(entry);
        }
        tag.put("items", list);
        if (this.customName != null) tag.putString("name", this.customName);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return this.handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }
}
