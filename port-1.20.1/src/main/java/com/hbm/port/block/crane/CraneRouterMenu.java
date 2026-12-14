package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ContainerCraneRouter}: 256 x 201, two panels of 3 x 5 filter slots at
 * (34 + k * 18 + j * 98, 17 + i * 26), player inventory at (47, 119)/(47, 177). Shift-click is
 * disabled like the original {@code transferStackInSlot}.
 */
public class CraneRouterMenu extends CraneMenu {
    private final Container container;
    private final ContainerData data;

    public CraneRouterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CraneRouterEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneRouterEntity.DATA_COUNT), null);
    }

    public CraneRouterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(CraneRouterEntity.INVENTORY_SIZE),
                new SimpleContainerData(CraneRouterEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public CraneRouterMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private CraneRouterMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(CraneRegistration.CRANE_ROUTER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof CraneRouterEntity router) target = router;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, CraneRouterEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CraneRouterEntity.DATA_COUNT);

        for (int panel = 0; panel < 2; panel++) {
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 5; column++) {
                    addSlot(new Slot(target, column + panel * 15 + row * 5,
                            34 + column * 18 + panel * 98, 17 + row * 26));
                }
            }
        }
        playerInventory(inventory, 47, 119);
        addDataSlots(data);
    }

    public int mode(int side) { return this.data.get(side); }

    @Override protected int filterSlots() { return CraneRouterEntity.FILTER_SLOTS; }

    @Override protected void cycleFilter(int slot) {
        if (this.container instanceof CraneRouterEntity router) router.nextMode(slot);
    }

    @Override protected void refreshPattern(int slot) {
        if (this.container instanceof CraneRouterEntity router) router.initPattern(this.slots.get(slot).getItem(), slot);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CraneRouterEntity router) || id < 0 || id >= CraneRouterEntity.MODE_COUNT) return false;
        router.cycleMode(id);
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CraneRouterEntity router
                ? router.stillValid(player) : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
