package com.hbm.port.machine.satellite;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Port of {@code api.hbm.entity.RadarEntry}: one blip of the radar target list, with the original
 * fields, the same {@code blipLevel} values as {@code IRadarDetectableNT} and the same wire order.
 */
public class RadarEntry {
    /** {@code IRadarDetectableNT.PLAYER}. */
    public static final int PLAYER = 11;
    /** {@code IRadarDetectableNT.SPECIAL}. */
    public static final int SPECIAL = 13;

    /** Lang key of the blip name, resolved by the GUI. */
    public String unlocalizedName;
    /** Dot type on the radar, and the redstone level in tier mode. */
    public int blipLevel;
    public int posX;
    public int posY;
    public int posZ;
    public int dim;
    public int entityID;
    /** Whether this entry counts for the redstone output. */
    public boolean redstone;

    public RadarEntry() { }

    public RadarEntry(String name, int level, int x, int y, int z, int dim, int entityID, boolean redstone) {
        this.unlocalizedName = name;
        this.blipLevel = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.dim = dim;
        this.entityID = entityID;
        this.redstone = redstone;
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(this.unlocalizedName == null ? "" : this.unlocalizedName);
        buffer.writeShort(this.blipLevel);
        buffer.writeInt(this.posX);
        buffer.writeInt(this.posY);
        buffer.writeInt(this.posZ);
        buffer.writeShort(this.dim);
        buffer.writeInt(this.entityID);
        buffer.writeBoolean(this.redstone);
    }

    public static RadarEntry read(FriendlyByteBuf buffer) {
        RadarEntry entry = new RadarEntry();
        entry.unlocalizedName = buffer.readUtf();
        entry.blipLevel = buffer.readShort();
        entry.posX = buffer.readInt();
        entry.posY = buffer.readInt();
        entry.posZ = buffer.readInt();
        entry.dim = buffer.readShort();
        entry.entityID = buffer.readInt();
        entry.redstone = buffer.readBoolean();
        return entry;
    }
}
