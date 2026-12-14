package com.hbm.port.machine.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineIGenerator}.
 *
 * <p>The original extends {@code TileEntityMachineBase(21)} and overrides {@code updateEntity()}
 * with an empty body; there is no fuel slot logic, no energy field and no packet. It is only the
 * inventory carrier of the "Industrial Generator Memorial" block. This port keeps the 21 slots,
 * the {@code container.iGenerator} display name and item NBT exactly. No menu is registered
 * because the original never opens one, so the slots are unreachable in game just like they are in
 * 1.7.10 (the only difference is that the leftover {@code ContainerIGenerator} class is not
 * ported, because it would be dead code).</p>
 */
public class IndustrialGeneratorEntity extends BlockEntity implements Container {
    /** {@code super(21)}. */
    public static final int INVENTORY_SIZE = 21;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);

    public IndustrialGeneratorEntity(BlockPos pos, BlockState state) {
        super(IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR_ENTITY, pos, state);
    }

    /** {@code getName()}: {@code container.iGenerator}. */
    public Component displayName() { return Component.translatable("container.hbm.iGenerator"); }

    public Component getDisplayName() { return this.displayName(); }

    /** {@code updateEntity()} is empty in the original, so no ticker is registered. */
    public void tick() { }

    /// INVENTORY ///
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

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
    }
}
