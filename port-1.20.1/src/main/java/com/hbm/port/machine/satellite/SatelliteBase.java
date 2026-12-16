package com.hbm.port.machine.satellite;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteBase}: the orbit registry entry with its
 * target pair, positional data for intercepts, the requestable item slots, the data-drive pair and
 * the original {@code settarget}/{@code gettarget}/{@code gettargetx}/{@code gettargetz}/{@code
 * getpositiondata} commands.
 *
 * <p>The effect subclasses live next to this class, one per 1.7.10 class: {@link SatelliteMapper},
 * {@link SatelliteScanner}, {@link SatelliteDeathRay}, {@link SatelliteResonator},
 * {@link SatelliteRelay}, {@link SatelliteMiner}, {@link SatelliteLunarMiner},
 * {@link SatelliteHorizons}, {@link SatellitePrecisionLaser}, {@link SatelliteDetector},
 * {@link SatelliteScience} and {@link SatelliteASAT}. {@code SatelliteRadar} (registry id 2) and
 * {@code SatelliteRayScan} (id 11) stay plain instances of this class: their 1.7.10 command
 * handlers read the radar target cache and the ray-event map, neither of which is part of this
 * slice.</p>
 *
 * <p>{@link #tryRequestItems} spawns the ported cargo lander ({@link SatelliteCargoPodEntity}) that
 * the original used: a pod from y 300 that descends, brakes near the calling pad and unloads into
 * the {@link SatDockEntity} after the original 100-tick landing timer.</p>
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
    /** Items the satellite will send down to a cargo landing pad; empty until a miner fills it. */
    public ItemStack[] requestableSlots = new ItemStack[0];
    /** The original {@code EnumDriveType} pair of the science satellite; null when unused. */
    public SatelliteDriveType driveInput;
    public SatelliteDriveType driveOutput;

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

    /** {@code SatelliteBase.getInfo(World)}: the original status lines of the link terminal. */
    public List<Component> getInfo(Level level) { return List.of(); }

    public void writeToNBT(CompoundTag tag) {
        tag.putInt("targetX", this.targetX);
        tag.putInt("targetZ", this.targetZ);
        tag.putString("tx", this.tx);
        tag.putInt("posX", this.posX);
        tag.putInt("posY", this.posY);
        tag.putInt("posZ", this.posZ);
        if (this.driveInput != null) tag.putInt("driveInput", this.driveInput.ordinal());
        if (this.driveOutput != null) tag.putInt("driveOutput", this.driveOutput.ordinal());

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
        this.driveInput = tag.contains("driveInput") ? SatelliteDriveType.byOrdinal(tag.getInt("driveInput")) : null;
        this.driveOutput = tag.contains("driveOutput") ? SatelliteDriveType.byOrdinal(tag.getInt("driveOutput")) : null;

        int itemCount = tag.getInt("itemCount");
        ListTag items = tag.getList("requestableSlots", Tag.TAG_COMPOUND);
        this.requestableSlots = new ItemStack[itemCount];
        for (int i = 0; i < items.size(); i++) {
            CompoundTag itemTag = items.getCompound(i);
            int slot = itemTag.getByte("slot") & 255;
            if (slot >= 0 && slot < this.requestableSlots.length) this.requestableSlots[slot] = ItemStack.of(itemTag);
        }
    }

    /** The check for if there's data available, may also call produceData if a cooldown elapsed. */
    public boolean hasData(Level level) {
        return this.driveInput != null && this.driveOutput != null;
    }

    public SatelliteDriveType getOutputData(SatelliteDriveType input) {
        return input == this.driveInput ? this.driveOutput : null;
    }

    public void produceData(SatelliteDriveType input, SatelliteDriveType output) {
        this.driveInput = input;
        this.driveOutput = output;
    }

    public void consumeData() {
        this.driveInput = null;
        this.driveOutput = null;
    }

    /** When a satellite is created, i.e. this frequency is occupied for the first time. */
    public void onOrbit(Level level, double x, double y, double z) {
        this.setTarget((int) Math.floor(x), (int) Math.floor(z));
        this.generateNewPositionInfo();
        if (level != null) {
            com.hbm.port.api.rtty.RTTYSystem.broadcast(level, CHAN_SATLINK,
                    "Established connection to " + getType() + " at " + targetX + " / " + targetZ);
        }
    }

    /** For subsequent items sent under the same frequency as an existing satellite. */
    public void onPartDelivered(Level level, ItemStack part) { }

    public void onUpdateTick(Level level) { }

    /**
     * Original {@code tryRequestItems}: a cargo pod starts at y 300 above the pad, descends and
     * unloads the requestable slots into the dock. The pod keeps the original array reference, so
     * the satellite is emptied exactly like the original {@code new ItemStack[0]}.
     */
    public boolean tryRequestItems(Level level, BlockPos pos) {
        if (level.isClientSide || this.requestableSlots == null || this.requestableSlots.length <= 0) return false;

        SatelliteCargoPodEntity pod = new SatelliteCargoPodEntity(level);
        pod.setup(pos.getY(), this.requestableSlots);
        pod.setPos(pos.getX() + 0.5D, SatelliteCargoPodEntity.SPAWN_HEIGHT, pos.getZ() + 0.5D);
        if (!level.addFreshEntity(pod)) return false;

        this.requestableSlots = new ItemStack[0];
        this.markDirty();
        return true;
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

    /** Original {@code onCoordAction}; the designator and coord items deliver their clicks here. */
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

    /** The original {@code ModItems.satellite.getUnlocalizedName(...) + ".name"} line. */
    protected static Component itemName(SatelliteType type) {
        return Component.translatable(SatelliteRegistration.satellite(type).getDescriptionId());
    }

    /** {@code IRORInteractive.parseInt} without the range clamp: malformed input reads as 0. */
    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    /**
     * {@code IRORInteractive.parseInt(value, min, max)} for the indexed replies. The original threw
     * a {@code RORFunctionException} on malformed or out-of-range input, which the RTTY terminal
     * turned into an error reply; the port has no ROR system, so an invalid index reads as -1 and
     * the indexed getters reply with an empty string instead.
     */
    protected static int parseIndex(String value, int min, int max) {
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed >= min && parsed <= max ? parsed : -1;
        } catch (RuntimeException exception) {
            return -1;
        }
    }

    @Override
    public String toString() {
        return "Satellite[" + this.id + "," + this.typeName.toLowerCase(Locale.ROOT) + "]";
    }
}
