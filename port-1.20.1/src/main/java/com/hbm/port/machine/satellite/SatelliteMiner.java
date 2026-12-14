package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteMiner}: one cargo load every fifteen minutes
 * of server ticks, 10 to 15 stacks drawn from the original asteroid pool.
 *
 * <p>{@link #SPEED} is the original {@code 1D / (15 * 60 * 20)}; the progress is saved as the
 * original {@code progress} double and a forced save is marked every 1,200 ticks. The original
 * class-to-pool map is kept so {@link SatelliteLunarMiner} registers its pool the same way.
 * {@code getCargoForItem} is omitted because its only caller is the unported NEI satellite handler;
 * the pool names themselves are unchanged.</p>
 */
public class SatelliteMiner extends SatelliteBase {
    public static final double SPEED = 1D / (15 * 60 * 20);
    /** {@code 10 + world.rand.nextInt(6)}. */
    public static final int ITEM_MIN = 10;
    public static final int ITEM_BOUND = 6;
    /** {@code world.getTotalWorldTime() % 1200 == 0}. */
    public static final int SAVE_INTERVAL = 1200;

    private static final Map<Class<? extends SatelliteMiner>, String> CARGO = new HashMap<>();

    static {
        registerCargo(SatelliteMiner.class, SatelliteCargo.POOL_SAT_MINER);
    }

    public double progress;

    public SatelliteMiner() { super(6, "ASTEROID_MINER"); }

    protected SatelliteMiner(int id, String typeName) { super(id, typeName); }

    @Override public boolean isTrackable() { return false; }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.MINER_ASTRO));
        info.add(Component.translatable("satellite.minerprogress", Math.round(this.progress * 100D) + "%"));
        return info;
    }

    @Override
    public void onUpdateTick(Level level) {
        if (this.requestableSlots.length <= 0) {
            this.progress += SPEED;

            if (this.progress >= 1D) {
                this.progress = 0D;
                SatelliteCargo pool = SatelliteCargo.get(this.getCargo());
                int amount = ITEM_MIN + level.random.nextInt(ITEM_BOUND);
                this.requestableSlots = new ItemStack[amount];
                for (int i = 0; i < amount; i++) this.requestableSlots[i] = pool.roll(level.random);
                this.markDirty();
            }

            if (level.getGameTime() % SAVE_INTERVAL == 0L) this.markDirty();
        }
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putDouble("progress", this.progress);
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.progress = tag.getDouble("progress");
    }

    /** Replaces the cargo pool of a miner class, exactly like the original static registration. */
    public static void registerCargo(Class<? extends SatelliteMiner> minerClass, String cargo) {
        CARGO.put(minerClass, cargo);
    }

    /** The pool name this miner's class was registered with. */
    public String getCargo() {
        return CARGO.get(this.getClass());
    }
}
