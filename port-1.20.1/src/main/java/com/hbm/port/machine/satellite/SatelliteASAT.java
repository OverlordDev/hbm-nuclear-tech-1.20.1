package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteASAT}: up to four anti-satellite missiles,
 * two per ammo delivery, and the original 50% hit roll against the target's positional data.
 *
 * <p>{@code ASATCreator.composeEffect} sent the client-only sky-debris packet
 * ({@code AuxParticlePacketNT("asat")}). The port has no sky-effect renderer, so
 * {@link #asatEffect} is a documented no-op; the destruction itself (removing the frequency from
 * the orbit registry) is complete.</p>
 */
public class SatelliteASAT extends SatelliteBase {
    public static final String CMD_GETMISSILECOUNT = "getmissilecount";
    public static final String CMD_FIRE = "fire";

    /** {@code MathHelper.clamp_int(missilesLoaded + 2, 0, 4)}. */
    public static final int MAX_MISSILES = 4;
    public static final int MISSILES_PER_DELIVERY = 2;

    public int missilesLoaded;

    public SatelliteASAT() { super(13, "ORBITAL_MISSILE_PLATFORM"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.ASAT));
        info.add(Component.translatable("satellite.missilesLoaded", this.missilesLoaded));
        return info;
    }

    @Override
    public void onPartDelivered(Level level, ItemStack part) {
        if (part.getItem() instanceof SatelliteItem) {
            if (SatelliteRegistry.typeOf(part) == SatelliteType.ASAT_AMMO) {
                this.missilesLoaded = Mth.clamp(this.missilesLoaded + MISSILES_PER_DELIVERY, 0, MAX_MISSILES);
            }
            this.markDirty();
        }
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putInt("missilesLoaded", this.missilesLoaded);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.missilesLoaded = tag.getInt("missilesLoaded");
    }

    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_GETMISSILECOUNT)) {
            this.tx = "" + this.missilesLoaded;
            return;
        }

        if (command[0].equals(CMD_FIRE) && command.length == 2) {
            if (this.missilesLoaded <= 0) {
                this.tx = "NO AMMO";
                return;
            }

            String target = command[1];
            SatelliteSavedData data = SatelliteSavedData.get(level);
            int freq = SatelliteRegistry.getFreqFromTargetId(level, target);

            if (data.isFreqTaken(freq) && (RAND.nextBoolean() || target.equals(this.getPositionData()))) {
                data.sats.remove(freq);
                data.setDirty();
                this.asatEffect(level);
                this.tx = "TARGET DESTROYED";
            } else {
                this.tx = "TARGET MISSED";
            }

            this.missilesLoaded--;
            this.markDirty();
        }
    }

    /**
     * Original {@code ASATCreator.composeEffect}: a client particle packet with sky debris and a
     * satellite explosion at a random x/z around y 250. No sky-effect renderer is part of this
     * slice, so nothing is spawned here.
     */
    protected void asatEffect(Level level) { }
}
