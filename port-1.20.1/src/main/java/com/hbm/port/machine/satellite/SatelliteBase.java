package com.hbm.port.machine.satellite;

import java.util.Locale;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteBase}: the orbit registry entry with its
 * target pair, positional data for intercepts, the requestable item slots and the original
 * {@code settarget}/{@code gettarget}/{@code gettargetx}/{@code gettargetz}/{@code
 * getpositiondata} commands.
 *
 * <p>The net-new behaviours of the 1.7.10 subclasses are not in this slice: no satellite here has
 * an orbital effect (laser, death ray, resonator, miner, scanner, ASAT), so one concrete class is
 * enough. The four satellites with an {@code onCoordAction} ({@code SatelliteDeathRay},
 * {@code SatellitePrecisionLaser}, {@code SatelliteHorizons}, {@code SatelliteResonator}) are
 * exactly the out-of-scope ones; the coord item still delivers the action to
 * {@link #onCoordAction}, which does nothing here. The drive/data exchange with the RTTY system
 * and the cargo pod of {@code tryRequestItems} are not ported either.</p>
 */
public class SatelliteBase {
    public static final Random RAND = new Random();

    /** {@code SatelliteBase.CHAN_SATLINK}; kept for the RTTY command surface. */
    public static final String CHAN_SATLINK = "SAT_LINK";

    public static final String CMD_SETTARGET = "settarget";
    public static final String CMD_GETTARGET = "gettarget";
    public static final String CMD_GETTARGETX = "gettargetx";
    public static final String CMD_GETTARGETZ = "gettargetz";
    public static final String CMD_GETPOSITIONDATA = "getpositiondata";

    /** Launch registry id 0..13, or -1 for a legacy entry without one. */
    public int id = -1;
    public int targetX;
    public int targetZ;
    public boolean isDirty;
    /** Last command reply, the original {@code tx}. */
    public String tx = "";
    /** Positional data for intercepts; the original randomises it on orbit. */
    public int posX;
    public int posY;
    public int posZ;
    /** Items the satellite will send down to a cargo landing pad; empty in this slice. */
    public ItemStack[] requestableSlots = new ItemStack[0];

    private String typeName = "UNKNOWN";

    public SatelliteBase() { }

    public SatelliteBase(int id, String typeName) {
        this.id = id;
        this.typeName = typeName;
    }

    public int getID() { return this.id; }

    /** {@code SatelliteBase.getType()}: the original per-class identifier string. */
    public String getType() { return this.typeName; }

    public void setTypeName(String typeName) { this.typeName = typeName; }

    /** If this satellite can be detected by tracking radar and targetable by ASAT weapons. */
    public boolean isTrackable() { return true; }

    public void writeToNBT(CompoundTag tag) {
        tag.putInt("targetX", this.targetX);
        tag.putInt("targetZ", this.targetZ);
        tag.putString("tx", this.tx);
        tag.putInt("posX", this.posX);
        tag.putInt("posY", this.posY);
        tag.putInt("posZ", this.posZ);

        tag.putInt("itemCount", this.requestableSlots.length);
        ListTag items = new ListTag();
        for (int i = 0; i < this.requestableSlots.length; i++) {
            if (this.requestableSlots[i] == null || this.requestableSlots[i].isEmpty()) continue;
            CompoundTag itemTag = new CompoundTag();
            itemTag.putByte("slot", (byte) i);
            this.requestableSlots[i].save(itemTag);
            items.add(itemTag);
        }
        tag.put("requestableSlots", items);
    }

    public void readFromNBT(CompoundTag tag) {
        this.targetX = tag.getInt("targetX");
        this.targetZ = tag.getInt("targetZ");
        this.tx = tag.getString("tx");

        if (tag.contains("posX")) {
            this.posX = tag.getInt("posX");
            this.posY = tag.getInt("posY");
            this.posZ = tag.getInt("posZ");
        } else {
            this.generateNewPositionInfo();
        }

        int itemCount = tag.getInt("itemCount");
        ListTag items = tag.getList("requestableSlots", Tag.TAG_COMPOUND);
        this.requestableSlots = new ItemStack[itemCount];
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i);
            int slot = itemTag.getByte("slot") & 255;
            if (slot >= 0 && slot < this.requestableSlots.length) this.requestableSlots[slot] = ItemStack.of(itemTag);
        }
    }

    /** When a satellite is created, i.e. this frequency is occupied for the first time. */
    public void onOrbit(Level level, double x, double y, double z) {
        this.setTarget((int) Math.floor(x), (int) Math.floor(z));
        this.generateNewPositionInfo();
    }

    /** For subsequent items sent under the same frequency as an existing satellite. */
    public void onPartDelivered(Level level, ItemStack part) { }

    public void onUpdateTick(Level level) { }

    /**
     * Original {@code tryRequestItems}: spawn a cargo pod above the pad and clear the requestable
     * slots. The pod entity is not part of this slice and no ported satellite fills the slots, so
     * the method reports "nothing to send" instead of spawning anything.
     */
    public boolean tryRequestItems(Level level, BlockPos pos) {
        return false;
    }

    public void onCommand(Level level, String... command) {
        this.onCommandTarget(level, command);
        this.onCommandImpl(level, command);
    }

    public void onCommandTarget(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_SETTARGET)) {
            if (command.length == 3) {
                this.targetX = parseInt(command[1]);
                this.targetZ = parseInt(command[2]);
            }
            if (command.length == 4) {
                this.targetX = parseInt(command[1]);
                this.targetZ = parseInt(command[3]);
            }
            return;
        }
        if (command[0].equals(CMD_GETTARGET)) {
            this.tx = this.targetX + ";" + this.targetZ;
            return;
        }
        if (command[0].equals(CMD_GETTARGETX)) {
            this.tx = "" + this.targetX;
            return;
        }
        if (command[0].equals(CMD_GETTARGETZ)) {
            this.tx = "" + this.targetZ;
            return;
        }
        if (command[0].equals(CMD_GETPOSITIONDATA)) {
            this.tx = this.getPositionData();
        }
    }

    public void setTarget(int x, int z) {
        this.targetX = x;
        this.targetZ = z;
    }

    public void onCommandImpl(Level level, String... command) { }

    /** Original {@code onCoordAction}; only the four out-of-scope satellites overrode it. */
    public void onCoordAction(Level level, Player player, int x, int y, int z) { }

    public void markDirty() { this.isDirty = true; }

    protected void generateNewPositionInfo() {
        this.posX = RAND.nextInt(100_000);
        this.posY = RAND.nextInt(100_000);
        this.posZ = RAND.nextInt(100_000);
    }

    public String getPositionData() {
        return this.posX + "-" + this.posY + "-" + this.posZ;
    }

    /** {@code IRORInteractive.parseInt} without the range clamp: malformed input reads as 0. */
    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    @Override
    public String toString() {
        return "Satellite[" + this.id + "," + this.typeName.toLowerCase(Locale.ROOT) + "]";
    }
}
