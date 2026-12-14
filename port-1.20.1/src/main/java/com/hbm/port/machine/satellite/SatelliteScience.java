package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteScience}: the fifteen minute flight-data
 * cooldown, the sensor-relay measurement cycle ({@code 100 * 60 * 60 * 20} ticks per relay) and the
 * space-assembler counters.
 *
 * <p>The drive pair uses {@link SatelliteDriveType}, the ported {@code EnumDriveType}, so
 * {@link #hasData} and {@link #getOutputData} behave exactly like the original. The drive items and
 * the {@code SpaceAssemblerRecipes} map are not ported: a delivered assembler part therefore only
 * increments {@code assemblerCount} (the original also queued the matching recipe), and the
 * assembler production branch of {@link #onUpdateTick} is skipped because it needs the recipe
 * outputs. The counters, progress and task-name queue still round-trip through the original NBT
 * keys. {@code BobMathUtil.format} is the original {@code "%,d"} grouping and is inlined.</p>
 */
public class SatelliteScience extends SatelliteBase {
    public static final int COOLDOWN = 15 * 60 * 20;
    public static final int SENSOR_DURATION = 100 * 60 * 60 * 20;

    public long lastScience;
    public int sensorProgress;
    public int sensorCount;
    public int assemblerCount;
    public double assemblerProgress;
    /** The original FIFO of assembler recipe names. */
    public final List<AssemblerTask> assemblerTasks = new ArrayList<>();

    public SatelliteScience() { super(12, "SCIENCE_PROBE"); }

    @Override
    public boolean hasData(Level level) {
        if (super.hasData(level)) return true;

        if (level.getGameTime() > this.lastScience + COOLDOWN) {
            this.produceData(SatelliteDriveType.DISK_EMPTY, SatelliteDriveType.DISK_FLIGHTDATA);
            this.lastScience = level.getGameTime();
            this.markDirty();
        }

        return super.hasData(level);
    }

    @Override
    public void onPartDelivered(Level level, ItemStack part) {
        if (part.getItem() instanceof SatelliteItem) {
            SatelliteType type = SatelliteRegistry.typeOf(part);
            if (type == SatelliteType.SCIENCE_SENSOR) this.sensorCount++;
            if (type == SatelliteType.SCIENCE_ASSEMBLER) this.assemblerCount++;
            this.markDirty();
            return;
        }

        /* SpaceAssemblerRecipes.INSTANCE.getRecipe(part) has no port counterpart: the assembler
         * queue cannot be filled from delivered items yet. */
    }

    @Override
    public void onUpdateTick(Level level) {
        /* Sensor relay: one measurement per installed relay per tick. */
        if (this.sensorProgress < SENSOR_DURATION) {
            if (this.sensorCount > 0) {
                this.sensorProgress += this.sensorCount;
                this.markDirty();
            }
        } else {
            this.sensorProgress = 0;
            this.produceData(SatelliteDriveType.DISK_EMPTY, SatelliteDriveType.DISK_ORBITDATA);
            this.markDirty();
        }

        /* Space assembler: needs SpaceAssemblerRecipes outputs, see the class javadoc. */
    }

    @Override
    public List<Component> getInfo(Level level) {
        int cooldown = (int) ((this.lastScience + COOLDOWN) - level.getGameTime());
        int seconds = cooldown / 20;

        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.SCIENCE));
        info.add(cooldown <= 0 ? Component.translatable("satellite.ready")
                : Component.translatable("satellite.cooldown", (seconds / 60) + "m" + (seconds % 60) + "s"));
        if (this.sensorCount > 0) {
            info.add(Component.translatable("satellite.sensors", this.sensorCount));
            info.add(Component.translatable("satellite.pending",
                    String.format(Locale.US, "%,d", SENSOR_DURATION - this.sensorProgress)));
        }
        if (this.driveOutput == SatelliteDriveType.DISK_ORBITDATA) {
            info.add(Component.translatable("satellite.data"));
        }
        if (this.assemblerCount > 0) {
            info.add(Component.translatable("satellite.assemblers", this.assemblerCount));
            info.add(Component.translatable("satellite.progress", (int) Math.round(this.assemblerProgress * 100D) + "%"));
            info.add(Component.translatable("satellite.queue", this.assemblerTasks.size()));
        }
        return info;
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putLong("lastScience", this.lastScience);
        tag.putInt("sensorProgress", this.sensorProgress);
        tag.putInt("sensorCount", this.sensorCount);
        tag.putInt("assemblerCount", this.assemblerCount);
        tag.putDouble("assemblerProgress", this.assemblerProgress);

        tag.putInt("taskCount", this.assemblerTasks.size());
        for (int i = 0; i < this.assemblerTasks.size(); i++) {
            tag.putString("task" + i, this.assemblerTasks.get(i).recipe);
        }
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.lastScience = tag.getLong("lastScience");
        this.sensorProgress = tag.getInt("sensorProgress");
        this.sensorCount = tag.getInt("sensorCount");
        this.assemblerCount = tag.getInt("assemblerCount");
        this.assemblerProgress = tag.getDouble("assemblerProgress");

        this.assemblerTasks.clear();
        int taskCount = tag.getInt("taskCount");
        for (int i = 0; i < taskCount; i++) {
            /* The original resolved the duration through the recipe map; its null-recipe fallback
             * duration is 1, which is what a restored task uses until the recipe map is ported. */
            this.assemblerTasks.add(new AssemblerTask(tag.getString("task" + i), 1));
        }
    }

    /** The original {@code AssemblerTask} without the recipe icon (needs {@code GenericRecipe}). */
    public static final class AssemblerTask {
        public final String recipe;
        public final int duration;

        public AssemblerTask(String recipe, int duration) {
            this.recipe = recipe;
            this.duration = duration;
        }
    }
}
