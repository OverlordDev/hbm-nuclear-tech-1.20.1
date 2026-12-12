package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared server-side state and GUI plumbing for the ten stage 2a panels.
 *
 * <p>The original tiles extended {@code TileEntityLoadedBase}, synced with
 * {@code networkPackNT} and received edits through {@code IControlReceiver}. This base keeps the
 * same split: every panel has a server tick, a persisted NBT form, a client mirror built from the
 * persisted form (plus the console's scan result), and a server-authoritative
 * {@link #receiveControl(Player, CompoundTag)}. There are no TESR animation fields.</p>
 */
public abstract class RbmkPanelEntity extends BlockEntity implements MenuProvider, RbmkControlReceiver {
    private final RbmkPanelKind kind;

    protected RbmkPanelEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, RbmkPanelKind kind) {
        super(type, pos, state);
        this.kind = kind;
    }

    public RbmkPanelKind getKind() {
        return this.kind;
    }

    /** Called from the block ticker; never on the client. */
    public void serverTick() {
        if (this.level == null || this.level.isClientSide) return;
        RbmkRtty.serverTick(this.level);
        this.periodicTick();
    }

    /** One panel update, used by {@link #serverTick} and directly by the game tests. */
    public abstract void periodicTick();

    /** Test/manual entry point: one update without the world-tick gate. */
    public void tickNow() {
        this.periodicTick();
    }

    /** Extra client-only fields (console scan columns and screen text) on top of the NBT form. */
    public CompoundTag clientTag() {
        return this.saveWithoutMetadata();
    }

    public void applyClientTag(CompoundTag tag) {
        this.load(tag);
    }

    public void onPlaced() { }

    public void rotatePanel() { }

    /** GUI button hook, server side. */
    public boolean handleButton(Player player, int id) {
        return false;
    }

    @Override
    public boolean hasPermission(Player player) {
        double range = this.kind == RbmkPanelKind.CONSOLE ? 20D : 15D;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) < range * range;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(this.kind.titleKey);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (player instanceof ServerPlayer server) RbmkPanelNetwork.sendSync(server, this.worldPosition, this.clientTag());
        return new RbmkPanelMenu(id, inventory, this);
    }
}
