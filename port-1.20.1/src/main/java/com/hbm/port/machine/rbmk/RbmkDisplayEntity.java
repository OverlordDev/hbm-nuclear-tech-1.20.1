package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKDisplay}: a 7 x 7 scan ({@code index = z * 7 + x}), refreshed
 * every ten ticks, with the same column data as the console plus the control-rod colour byte.
 * The 7 x 7 panel model is replaced by a static {@code rbmk_display} cube; rotation still uses
 * the original quarter-turn lookup table.
 */
public class RbmkDisplayEntity extends RbmkPanelEntity {
    public static final int GRID = 7;
    public static final int COLUMN_COUNT = GRID * GRID;

    private int targetX;
    private int targetY;
    private int targetZ;
    private byte rotation;
    public RbmkConsoleEntity.RbmkColumn[] columns = new RbmkConsoleEntity.RbmkColumn[COLUMN_COUNT];

    public RbmkDisplayEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_DISPLAY_ENTITY.get(), pos, state, RbmkPanelKind.DISPLAY);
        this.setTarget(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.getGameTime() % 10 == 0) this.rescan();
    }

    /** One scan, used by the tick gate and directly by the game tests. */
    public void rescan() {
        if (this.level == null) return;
        for (int index = 0; index < this.columns.length; index++) {
            int rx = this.getXFromIndex(index);
            int rz = this.getZFromIndex(index);
            BlockPos pos = new BlockPos(this.targetX + rx, this.targetY, this.targetZ + rz);
            if (this.level.getBlockEntity(pos) instanceof RbmkColumnEntity column) {
                this.columns[index] = new RbmkConsoleEntity.RbmkColumn(column.getConsoleType(), column.getNBTForConsole());
                this.columns[index].data.putDouble("heat", column.heat);
                this.columns[index].data.putDouble("maxHeat", column.maxHeat());
                this.columns[index].data.putByte("indicator", (byte) column.craneIndicator);
                if (column instanceof RbmkControlManualEntity control) {
                    this.columns[index].data.putByte("color", (byte) control.color);
                }
            } else {
                this.columns[index] = null;
            }
        }
    }

    public void setTarget(int x, int y, int z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        this.setChanged();
    }

    public int getTargetX() { return this.targetX; }
    public int getTargetY() { return this.targetY; }
    public int getTargetZ() { return this.targetZ; }
    public byte getRotation() { return this.rotation; }

    public void rotate() {
        this.rotation = (byte) ((this.rotation + 1) % 4);
        this.setChanged();
    }

    public int getXFromIndex(int col) {
        int i = col % GRID - 3;
        int j = col / GRID - 3;
        return switch (this.rotation) {
            case 1 -> -j;
            case 2 -> -i;
            case 3 -> j;
            default -> i;
        };
    }

    public int getZFromIndex(int col) {
        int i = col % GRID - 3;
        int j = col / GRID - 3;
        return switch (this.rotation) {
            case 1 -> i;
            case 2 -> -j;
            case 3 -> -i;
            default -> j;
        };
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        if (data.contains("rotation")) this.rotate();
    }

    @Override
    public void onPlaced() {
        this.setTarget(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ());
    }

    @Override
    public void rotatePanel() {
        this.rotate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("tX", this.targetX);
        tag.putInt("tY", this.targetY);
        tag.putInt("tZ", this.targetZ);
        tag.putByte("rotation", this.rotation);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.targetX = tag.getInt("tX");
        this.targetY = tag.getInt("tY");
        this.targetZ = tag.getInt("tZ");
        this.rotation = tag.getByte("rotation");
    }
}
