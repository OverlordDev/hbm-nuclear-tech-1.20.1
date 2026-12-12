package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * The single menu used by the console and the six configurable panels. It has no slots: the
 * original screens were plain {@code GuiScreen}s bound to a synced tile entity, and this port
 * keeps that model. The menu only carries the panel position/kind and validates distance.
 */
public class RbmkPanelMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final RbmkPanelKind kind;
    private final boolean serverSide;

    public RbmkPanelMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), RbmkPanelKind.byId(buffer.readByte()), false);
    }

    public RbmkPanelMenu(int id, Inventory inventory, RbmkPanelEntity panel) {
        this(id, inventory, panel.getBlockPos(), panel.getKind(), true);
    }

    private RbmkPanelMenu(int id, Inventory inventory, BlockPos pos, RbmkPanelKind kind, boolean serverSide) {
        super(RbmkPanelRegistration.RBMK_PANEL_MENU.get(), id);
        this.pos = pos;
        this.kind = kind;
        this.serverSide = serverSide;
    }

    public BlockPos pos() {
        return this.pos;
    }

    public RbmkPanelKind kind() {
        return this.kind;
    }

    @Override
    public boolean stillValid(Player player) {
        double range = this.kind == RbmkPanelKind.CONSOLE ? 20D : 15D;
        return player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) < range * range;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return this.serverSide && player.level().getBlockEntity(this.pos) instanceof RbmkPanelEntity panel
                && panel.handleButton(player, id);
    }
}
