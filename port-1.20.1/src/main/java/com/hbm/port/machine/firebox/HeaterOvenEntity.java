package com.hbm.port.machine.firebox;

import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.machine.oven.OvenRegistration;
import com.hbm.port.module.ModuleBurnTime;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityHeaterOven}: the firebox with the original heater oven values plus
 * the heat pulled from the {@link IHeatSource} directly below at 50% efficiency. The config
 * file of the original is not ported; the values are the compiled-in defaults.
 */
public class HeaterOvenEntity extends FireboxEntity {
    public static final int BASE_HEAT = 500;
    public static final double TIME_MULT = 0.125D;
    public static final int MAX_HEAT = 500_000;
    public static final double HEAT_EFF = 0.5D;
    /** TileEntityHeaterOven.burnModule, values unchanged. */
    public static final ModuleBurnTime HEATER_OVEN_MODULE = new ModuleBurnTime()
            .setLigniteTimeMod(1.25)
            .setCoalTimeMod(1.25)
            .setCokeTimeMod(1.25)
            .setSolidTimeMod(1.5)
            .setRocketTimeMod(1.5)
            .setBalefireTimeMod(0.5)
            .setLigniteHeatMod(2)
            .setCoalHeatMod(2)
            .setCokeHeatMod(2)
            .setSolidHeatMod(3)
            .setRocketHeatMod(5)
            .setBalefireHeatMod(15);

    public HeaterOvenEntity(BlockPos pos, BlockState state) { super(OvenRegistration.HEATER_OVEN_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HeaterOvenEntity oven) { oven.tick(level, pos, state); }

    /** TileEntityHeaterOven.tryPullHeat. */
    @Override protected void pullHeat(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos.below()) instanceof IHeatSource source)) return;
        int toPull = Math.max(Math.min(source.getHeatStored(), getMaxHeat() - heatEnergy), 0);
        heatEnergy += (int) (toPull * HEAT_EFF);
        source.useUpHeat(toPull);
    }

    @Override public ModuleBurnTime getModule() { return HEATER_OVEN_MODULE; }
    @Override public int getBaseHeat() { return BASE_HEAT; }
    @Override public double getTimeMult() { return TIME_MULT; }
    @Override public int getMaxHeat() { return MAX_HEAT; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.heater_oven"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new HeaterOvenMenu(id, inventory, this, data()); }
}
