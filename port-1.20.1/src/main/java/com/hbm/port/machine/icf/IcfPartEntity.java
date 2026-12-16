package com.hbm.port.machine.icf;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the five reactor port cells, the 1.20 counterpart of the original
 * {@code TileEntityProxyCombo().inventory().fluid()} dummy created for metadata 6 and above.
 *
 * <p>Fluid participation resolves to the core through the shared proxy layer; the inventory
 * half forwards the core's {@link WorldlyContainer} so hoppers can feed the five pellet inputs
 * and pull the five depleted outputs through any port, exactly like the original inventory
 * proxy. Migrated to {@link DummyProxyEntity} in {@code dummyable3} with the original
 * inventory+fluid flags; the {@code WorldlyContainer} forwarding is kept because hoppers
 * address the port cell through that interface.</p>
 */
public class IcfPartEntity extends DummyProxyEntity implements WorldlyContainer {
    public IcfPartEntity(BlockPos pos, BlockState state) {
        super(IcfRegistration.ICF_PART_ENTITY.get(), pos, state);
        this.inventory().fluid();
    }

    @Nullable
    public IcfReactorEntity core() {
        return this.getTE() instanceof IcfReactorEntity reactor ? reactor : null;
    }

    @Override
    @Nullable
    public IFluidUser getFluidCore() {
        return this.core();
    }

    /// INVENTORY PROXY ///

    @Override
    public int getContainerSize() {
        IcfReactorEntity core = this.core();
        return core == null ? 0 : core.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        IcfReactorEntity core = this.core();
        return core == null || core.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        IcfReactorEntity core = this.core();
        return core == null ? ItemStack.EMPTY : core.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        IcfReactorEntity core = this.core();
        return core == null ? ItemStack.EMPTY : core.removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        IcfReactorEntity core = this.core();
        return core == null ? ItemStack.EMPTY : core.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        IcfReactorEntity core = this.core();
        if (core != null) core.setItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        IcfReactorEntity core = this.core();
        return core != null && core.stillValid(player);
    }

    @Override
    public void clearContent() {
        IcfReactorEntity core = this.core();
        if (core != null) core.clearContent();
    }

    @Override
    public void setChanged() {
        IcfReactorEntity core = this.core();
        if (core != null) core.setChanged();
        super.setChanged();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        IcfReactorEntity core = this.core();
        return core == null ? new int[0] : core.getSlotsForFace(side);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        IcfReactorEntity core = this.core();
        return core != null && core.canPlaceItemThroughFace(slot, stack, side);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        IcfReactorEntity core = this.core();
        return core != null && core.canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    public int getMaxStackSize() {
        IcfReactorEntity core = this.core();
        return core == null ? 64 : core.getMaxStackSize();
    }
}
