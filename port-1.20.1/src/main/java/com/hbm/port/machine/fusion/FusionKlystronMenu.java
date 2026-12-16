package com.hbm.port.machine.fusion;
import com.hbm.port.api.energy.BatterySlots;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerFusionKlystron}: the battery slot at (8, 72) and the original player
 * inventory at (17, 118) and (17, 176). The slot is inert because {@code IBatteryItem} is not
 * ported; the output target is edited through the screen's text field.
 */
public class FusionKlystronMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public FusionKlystronMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FusionKlystronEntity.INVENTORY_SIZE), new SimpleContainerData(FusionData.KLYSTRON_COUNT));
    }

    public FusionKlystronMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FusionRegistration.FUSION_KLYSTRON_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, FusionKlystronEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, FusionData.KLYSTRON_COUNT);

        this.addSlot(new Slot(container, 0, 8, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 17 + col * 18, 118 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 17 + col * 18, 176));
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container instanceof FusionKlystronEntity klystron ? klystron.stillValid(player) : this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public long power() { return FusionData.readLong(this.data, FusionData.KL_POWER); }
    public long maxPower() { return Math.max(FusionData.readLong(this.data, FusionData.KL_MAX_POWER), 1_000_000L); }
    public long output() { return FusionData.readLong(this.data, FusionData.KL_OUTPUT); }
    public long outputTarget() { return FusionData.readLong(this.data, FusionData.KL_TARGET); }
    public int airFill() { return FusionData.readInt2(this.data, FusionData.KL_AIR_FILL); }
    public int airType() { return this.data.get(FusionData.KL_AIR_TYPE); }
    public int airCapacity() { return FusionKlystronEntity.AIR_TANK; }
    public net.minecraft.core.BlockPos pos() { return net.minecraft.core.BlockPos.of(FusionData.readLong(this.data, FusionData.KL_POS)); }
}
