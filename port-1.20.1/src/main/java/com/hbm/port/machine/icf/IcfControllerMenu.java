package com.hbm.port.machine.icf;

import com.hbm.port.machine.ShortSync;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Status menu of the ICF laser controller. The 1.7.10 controller has no GUI (its right click only
 * assembles); this read-only menu, opened with a sneak-click, exposes the original controller
 * values synced through {@link ContainerData}: assembled flag, power and capacity in 15-bit
 * halves, the cell/emitter/capacitor/turbo counts from {@code TileEntityICFController.setup}, the
 * port count and the laser length. It has no machine slots, only the player inventory.
 */
public final class IcfControllerMenu extends AbstractContainerMenu {
    private final ContainerData containerData;
    @Nullable private final BlockPos pos;

    public IcfControllerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainerData(IcfControllerEntity.DATA_COUNT), null);
    }

    public IcfControllerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainerData(IcfControllerEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public IcfControllerMenu(int id, Inventory inventory, ContainerData data, @Nullable BlockPos pos) {
        super(IcfRegistration.ICF_CONTROLLER_MENU.get(), id);
        checkContainerDataCount(data, IcfControllerEntity.DATA_COUNT);
        this.containerData = data;
        this.pos = pos;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public boolean assembled() { return this.data(0) != 0; }
    public long power() { return ShortSync.join(this.data(1), this.data(2)); }
    public long maxPower() { return ShortSync.join(this.data(3), this.data(4)); }
    public int cellCount() { return this.data(5); }
    public int emitterCount() { return this.data(6); }
    public int capacitorCount() { return this.data(7); }
    public int turbochargerCount() { return this.data(8); }
    public int laserLength() { return this.data(9); }
    public int portCount() { return this.data(10); }

    private int data(int index) {
        return this.containerData.get(index);
    }

    public ContainerData containerData() { return this.containerData; }

    @Override public boolean stillValid(Player player) {
        return this.pos == null || player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64D;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
