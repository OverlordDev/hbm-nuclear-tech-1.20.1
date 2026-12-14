package com.hbm.port.block.crane;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneUnboxer} (23 slots: 0..20 the unpacking
 * buffer, 21 the stack upgrade, 22 the ejection-speed upgrade).
 *
 * <p>Boxes land in slots 0..20. Every {@code delay} ticks (20, or 10/5/2 with the ejector tiers)
 * while unpowered, the first non-empty buffer slot ejects up to {@code amount} items (1, or 4/16/64
 * with the stack tiers) through the block's input face - the original
 * {@code getInputSide()} switcheroo - onto the belt, which in this port is the adjacent container.
 * The remainder is dropped where the belt item would have travelled.</p>
 */
public class CraneUnboxerEntity extends CraneBlockEntity implements MenuProvider, CraneTransfer.PackageReceiver {
    public static final int BUFFER_END = 21;
    public static final int SLOT_STACK = 21;
    public static final int SLOT_EJECTOR = 22;
    public static final int INVENTORY_SIZE = 23;
    public static final int DEFAULT_DELAY = 20;

    public CraneUnboxerEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_UNBOXER_ENTITY.get(), pos, state, INVENTORY_SIZE);
    }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.craneUnboxer"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneUnboxerMenu(id, inventory, this);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        int delay = delayTicks();
        if (this.level.getGameTime() % delay != 0 || this.level.hasNeighborSignal(this.worldPosition)) return;
        ejectTick();
    }

    /** One ejection pass toward the input face; public for the contract tests. */
    public boolean ejectTick() {
        if (this.level == null) return false;
        int amount = amountPerOperation();
        Direction outputSide = getInputSide();
        Container target = CraneTransfer.containerAt(this.level, this.worldPosition, outputSide);
        if (target == null) return false;

        for (int i = 0; i < BUFFER_END; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) continue;
            int toSend = Math.min(amount, stack.getCount());
            ItemStack moving = stack.copy();
            moving.setCount(toSend);
            ItemStack remainder = CraneTransfer.insert(target, outputSide.getOpposite(), moving);
            CraneTransfer.dropAt(this.level, this.worldPosition, outputSide, remainder);
            stack.shrink(toSend);
            if (stack.isEmpty()) this.items.set(i, ItemStack.EMPTY);
            setChanged();
            return true;
        }
        return false;
    }

    public int delayTicks() {
        int tier = CraneUpgradeItem.tierOf(this.items.get(SLOT_EJECTOR).getItem(), CraneUpgradeItem.Kind.EJECTOR);
        return switch (tier) { case 0 -> 10; case 1 -> 5; case 2 -> 2; default -> DEFAULT_DELAY; };
    }

    public int amountPerOperation() {
        int tier = CraneUpgradeItem.tierOf(this.items.get(SLOT_STACK).getItem(), CraneUpgradeItem.Kind.STACK);
        return switch (tier) { case 0 -> 4; case 1 -> 16; case 2 -> 64; default -> 1; };
    }

    /** {@code CraneUnboxer.onPackageEnter}: every stack into slots 0..20, remainder dropped. */
    @Override public void acceptPackage(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            ItemStack remainder = CraneTransfer.insert(this, null, stack.copy());
            if (this.level != null) CraneTransfer.dropAt(this.level, this.worldPosition, null, remainder);
        }
        setChanged();
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_STACK) return CraneUpgradeItem.tierOf(stack.getItem(), CraneUpgradeItem.Kind.STACK) >= 0;
        if (slot == SLOT_EJECTOR) return CraneUpgradeItem.tierOf(stack.getItem(), CraneUpgradeItem.Kind.EJECTOR) >= 0;
        return slot >= 0 && slot < BUFFER_END;
    }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] all = new int[BUFFER_END];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot < BUFFER_END; }

    @Override public void dropOnBreak() { dropRange(0, INVENTORY_SIZE); }
}
