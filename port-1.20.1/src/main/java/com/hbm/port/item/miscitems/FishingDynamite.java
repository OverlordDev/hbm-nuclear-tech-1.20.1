package com.hbm.port.item.miscitems;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code ItemGrenadeFishing(3).explode}: a radius-3 non-destructive explosion at
 * {@code y + 0.25}, then 15 attempts in a 15-block cube to find water and spawn a fishing item at
 * its centre with upward motion 1.
 *
 * <p>Deviations: the original {@code EntityItemBuoyant} (which follows flowing water) is replaced
 * by a vanilla {@link ItemEntity} with motionY = 1. Loot uses the vanilla fishing fish sub-table
 * ({@code minecraft:gameplay/fishing/fish}) with luck 0 as the closest 1.20.1 equivalent of
 * Forge 1.7.10's {@code FishingHooks.getRandomFishable(rand, chance, 0, 100)}, where speed 100
 * reduces junk and treasure to near zero; the port file has no vanilla fishing-hook helper.</p>
 */
public final class FishingDynamite {
    public static final float BLAST_RADIUS = 3F;
    public static final int LOOT_ATTEMPTS = 15;
    public static final int LOOT_RANGE = 15;

    private FishingDynamite() { }

    public static void explode(Level level, double x, double y, double z) {
        level.explode(null, x, y + 0.25D, z, BLAST_RADIUS, false, Level.ExplosionInteraction.NONE);
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        java.util.Random random = new java.util.Random(level.random.nextLong());
        for (int i = 0; i < LOOT_ATTEMPTS; i++) {
            int rx = ix + random.nextInt(LOOT_RANGE) - 7;
            int ry = iy + random.nextInt(LOOT_RANGE) - 7;
            int rz = iz + random.nextInt(LOOT_RANGE) - 7;
            BlockPos pos = new BlockPos(rx, ry, rz);
            if (!level.getBlockState(pos).getFluidState().is(FluidTags.WATER)) continue;
            ItemStack loot = randomLoot(level, rx + 0.5D, ry + 0.5D, rz + 0.5D, random);
            if (loot.isEmpty()) continue;
            ItemEntity item = new ItemEntity(level, rx + 0.5D, ry + 0.5D, rz + 0.5D, loot.copy());
            item.setDeltaMovement(0D, 1D, 0D);
            level.addFreshEntity(item);
        }
    }

    /** Vanilla fish sub-table stand-in for the original speed-100 fishing roll. */
    public static ItemStack randomLoot(Level level, double x, double y, double z, java.util.Random random) {
        if (!(level instanceof ServerLevel server)) return ItemStack.EMPTY;
        LootTable table = server.getServer().getLootData().getLootTable(BuiltInLootTables.FISHING_FISH);
        LootParams params = new LootParams.Builder(server)
                .withParameter(LootContextParams.ORIGIN, new Vec3(x, y, z))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .withLuck(0F)
                .create(LootContextParamSets.FISHING);
        List<ItemStack> items = table.getRandomItems(params);
        for (ItemStack stack : items) if (!stack.isEmpty()) return stack;
        return ItemStack.EMPTY;
    }
}
