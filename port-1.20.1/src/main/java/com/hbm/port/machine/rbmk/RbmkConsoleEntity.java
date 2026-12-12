package com.hbm.port.machine.rbmk;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKConsole}.
 *
 * <p>Scan contract: a 15 x 15 array centred on {@code target}, index {@code z * 15 + x}; the
 * original reads the column at {@code targetY} exactly, so the stage-1 single-block columns are
 * found there directly instead of through {@code findCore} on a four-high stack. Every ten ticks
 * all 225 cells are rebuilt with the column console type and console NBT, the flux buffer shifts
 * one slot and receives the sum of the scanned rods' last flux. Screens six, each with a type and
 * a selected column list, average their columns and produce the original display strings.</p>
 *
 * <p>Control packets keep the original keys: {@code level}/{@code sel_<index>} for manual rods,
 * {@code toggle} to cycle a screen, {@code id}/{@code s<index>} to assign columns and
 * {@code assignColor}/{@code cols} for rod colour groups. The compressor key targets RBMK boilers,
 * which do not exist in the port yet, so it is accepted and ignored. The original linking tool is
 * absent; a freshly placed console centres its scan on its own block, and {@link #setTarget} is the
 * public link entry point.</p>
 */
public class RbmkConsoleEntity extends RbmkPanelEntity {
    public static final int FLUX_DISPLAY_BUFFER = 60;
    public static final int GRID = 15;
    public static final int COLUMN_COUNT = GRID * GRID;

    private int targetX;
    private int targetY;
    private int targetZ;
    private byte rotation;

    public int[] fluxBuffer = new int[FLUX_DISPLAY_BUFFER];
    public RbmkColumn[] columns = new RbmkColumn[COLUMN_COUNT];
    public RBMKScreen[] screens = new RBMKScreen[6];

    public RbmkConsoleEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_CONSOLE_ENTITY.get(), pos, state, RbmkPanelKind.CONSOLE);
        for (int i = 0; i < this.screens.length; i++) this.screens[i] = new RBMKScreen();
        this.setTarget(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.getGameTime() % 10 == 0) {
            this.rescan();
            this.prepareScreenInfo();
        }
    }

    /** One full rescan, used by the tick gate and by the game tests. */
    public void refresh() {
        this.rescan();
        this.prepareScreenInfo();
    }

    private void rescan() {
        if (this.level == null) return;
        double flux = 0D;

        for (int index = 0; index < this.columns.length; index++) {
            int rx = this.getXFromIndex(index);
            int rz = this.getZFromIndex(index);
            BlockPos pos = new BlockPos(this.targetX + rx, this.targetY, this.targetZ + rz);

            if (this.level.getBlockEntity(pos) instanceof RbmkColumnEntity column) {
                this.columns[index] = new RbmkColumn(column.getConsoleType(), column.getNBTForConsole());
                this.columns[index].data.putDouble("heat", column.heat);
                this.columns[index].data.putDouble("maxHeat", column.maxHeat());
                this.columns[index].data.putByte("indicator", (byte) column.craneIndicator);
                if (column.isModerated()) this.columns[index].data.putBoolean("moderated", true);
                if (column instanceof RbmkRodEntity rod) flux += rod.lastFluxQuantity;
            } else {
                this.columns[index] = null;
            }
        }

        for (int i = 0; i < this.fluxBuffer.length - 1; i++) this.fluxBuffer[i] = this.fluxBuffer[i + 1];
        this.fluxBuffer[this.fluxBuffer.length - 1] = (int) flux;
    }

    private void prepareScreenInfo() {
        for (RBMKScreen screen : this.screens) {
            if (screen.type == ScreenType.NONE) {
                screen.display = null;
                continue;
            }

            double value = 0D;
            int count = 0;
            for (Integer index : screen.columns) {
                if (index == null || index < 0 || index >= this.columns.length) continue;
                RbmkColumn column = this.columns[index];
                if (column == null) continue;
                switch (screen.type) {
                    case COL_TEMP -> {
                        count++;
                        value += column.data.getDouble("heat");
                    }
                    case FUEL_DEPLETION -> {
                        if (column.data.contains("enrichment")) {
                            count++;
                            value += 100D - column.data.getDouble("enrichment") * 100D;
                        }
                    }
                    case FUEL_POISON -> {
                        if (column.data.contains("xenon")) {
                            count++;
                            value += column.data.getDouble("xenon");
                        }
                    }
                    case FUEL_TEMP -> {
                        if (column.data.contains("c_heat")) {
                            count++;
                            value += column.data.getDouble("c_heat");
                        }
                    }
                    case ROD_EXTRACTION -> {
                        if (column.data.contains("level")) {
                            count++;
                            value += column.data.getDouble("level") * 100D;
                        }
                    }
                    case NONE -> { }
                }
            }

            double result = value / (double) count;
            String text = ((int) (result * 10)) / 10D + "";
            screen.display = switch (screen.type) {
                case COL_TEMP -> "rbmk.screen.temp=" + text + "\u00B0C";
                case FUEL_DEPLETION -> "rbmk.screen.depletion=" + text + "%";
                case FUEL_POISON -> "rbmk.screen.xenon=" + text + "%";
                case FUEL_TEMP -> "rbmk.screen.core=" + text + "\u00B0C";
                case ROD_EXTRACTION -> "rbmk.screen.rod=" + text + "%";
                case NONE -> null;
            };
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
        int i = col % GRID - 7;
        int j = col / GRID - 7;
        return switch (this.rotation) {
            case 1 -> -j;
            case 2 -> -i;
            case 3 -> j;
            default -> i;
        };
    }

    public int getZFromIndex(int col) {
        int i = col % GRID - 7;
        int j = col / GRID - 7;
        return switch (this.rotation) {
            case 1 -> i;
            case 2 -> -j;
            case 3 -> -i;
            default -> j;
        };
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        if (data.contains("level")) {
            Set<String> keys = data.getAllKeys();
            for (String key : keys) {
                if (!key.startsWith("sel_")) continue;
                int index = data.getInt(key);
                if (index < 0 || index >= COLUMN_COUNT) continue;
                BlockPos pos = new BlockPos(this.targetX + this.getXFromIndex(index), this.targetY,
                        this.targetZ + this.getZFromIndex(index));
                if (this.level != null && this.level.getBlockEntity(pos) instanceof RbmkControlManualEntity rod) {
                    rod.startingLevel = rod.level;
                    rod.setTarget(Math.max(0D, Math.min(1D, data.getDouble("level"))));
                    rod.setChanged();
                }
            }
        }

        if (data.contains("toggle")) {
            int slot = data.getByte("toggle");
            if (slot >= 0 && slot < this.screens.length) {
                int next = this.screens[slot].type.ordinal() + 1;
                this.screens[slot].type = ScreenType.values()[next % ScreenType.values().length];
                this.setChanged();
            }
        }

        if (data.contains("id")) {
            int slot = data.getByte("id");
            if (slot >= 0 && slot < this.screens.length) {
                List<Integer> list = new ArrayList<>();
                for (int i = 0; i < COLUMN_COUNT; i++) if (data.getBoolean("s" + i)) list.add(i);
                this.screens[slot].columns = list.toArray(new Integer[0]);
                this.setChanged();
            }
        }

        if (data.contains("assignColor")) {
            int color = data.getByte("assignColor");
            int[] cols = data.getIntArray("cols");
            for (int index : cols) {
                if (index < 0 || index >= COLUMN_COUNT) continue;
                BlockPos pos = new BlockPos(this.targetX + this.getXFromIndex(index), this.targetY,
                        this.targetZ + this.getZFromIndex(index));
                if (this.level != null && this.level.getBlockEntity(pos) instanceof RbmkControlManualEntity rod) {
                    rod.color = color >= 0 && color <= 4 ? color : -1;
                    rod.setChanged();
                }
            }
            this.setChanged();
        }

        // "compressor" belonged to RBMK boilers; no boiler column is ported yet, so it is a no-op.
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
    public CompoundTag clientTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        ListTag columnsTag = new ListTag();
        for (RbmkColumn column : this.columns) {
            CompoundTag entry = new CompoundTag();
            if (column == null) {
                entry.putByte("t", (byte) -1);
            } else {
                entry.putByte("t", (byte) column.type.ordinal());
                entry.put("d", column.data.copy());
            }
            columnsTag.add(entry);
        }
        tag.put("cols", columnsTag);
        tag.putIntArray("flux", this.fluxBuffer);
        ListTag display = new ListTag();
        for (RBMKScreen screen : this.screens) {
            display.add(net.minecraft.nbt.StringTag.valueOf(screen.display == null ? "" : screen.display));
        }
        tag.put("disp", display);
        return tag;
    }

    @Override
    public void applyClientTag(CompoundTag tag) {
        this.load(tag);
        if (tag.contains("cols")) {
            ListTag columnsTag = tag.getList("cols", Tag.TAG_COMPOUND);
            for (int i = 0; i < this.columns.length && i < columnsTag.size(); i++) {
                CompoundTag entry = columnsTag.getCompound(i);
                int type = entry.getByte("t");
                this.columns[i] = type < 0 ? null : new RbmkColumn(RbmkColumnType.values()[type], entry.getCompound("d"));
            }
        }
        if (tag.contains("disp")) {
            ListTag display = tag.getList("disp", Tag.TAG_STRING);
            for (int i = 0; i < this.screens.length && i < display.size(); i++) {
                String text = display.getString(i);
                this.screens[i].display = text.isEmpty() ? null : text;
            }
        }
        if (tag.contains("flux")) {
            int[] flux = tag.getIntArray("flux");
            for (int i = 0; i < this.fluxBuffer.length && i < flux.length; i++) this.fluxBuffer[i] = flux[i];
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("tX", this.targetX);
        tag.putInt("tY", this.targetY);
        tag.putInt("tZ", this.targetZ);
        tag.putByte("rotation", this.rotation);
        for (int i = 0; i < this.screens.length; i++) {
            tag.putByte("t" + i, (byte) this.screens[i].type.ordinal());
            tag.putIntArray("s" + i, java.util.Arrays.stream(this.screens[i].columns).mapToInt(Integer::intValue).toArray());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.targetX = tag.getInt("tX");
        this.targetY = tag.getInt("tY");
        this.targetZ = tag.getInt("tZ");
        this.rotation = tag.getByte("rotation");
        if (tag.contains("t0")) {
            for (int i = 0; i < this.screens.length; i++) {
                int ordinal = tag.getByte("t" + i);
                if (ordinal >= 0 && ordinal < ScreenType.values().length) {
                    this.screens[i].type = ScreenType.values()[ordinal];
                }
                this.screens[i].columns = java.util.Arrays.stream(tag.getIntArray("s" + i)).boxed().toArray(Integer[]::new);
            }
        }
    }

    public static class RbmkColumn {
        public final RbmkColumnType type;
        public final CompoundTag data;

        public RbmkColumn(RbmkColumnType type, CompoundTag data) {
            this.type = type;
            this.data = data == null ? new CompoundTag() : data;
        }
    }

    public static class RBMKScreen {
        public ScreenType type = ScreenType.NONE;
        public Integer[] columns = new Integer[0];
        public String display = null;

        public RBMKScreen() { }

        public RBMKScreen(ScreenType type, Integer[] columns, String display) {
            this.type = type;
            this.columns = columns;
            this.display = display;
        }
    }

    public enum ScreenType {
        NONE(0 * 18),
        COL_TEMP(1 * 18),
        ROD_EXTRACTION(2 * 18),
        FUEL_DEPLETION(3 * 18),
        FUEL_POISON(4 * 18),
        FUEL_TEMP(5 * 18);

        public final int offset;

        ScreenType(int offset) {
            this.offset = offset;
        }
    }
}
