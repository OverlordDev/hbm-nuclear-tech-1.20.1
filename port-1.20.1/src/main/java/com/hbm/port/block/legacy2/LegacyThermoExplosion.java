package com.hbm.port.block.legacy2;

import com.hbm.port.block.deco.DecoRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.explosion.ExplosionThermo} for the two thermo bombs: {@code freeze},
 * {@code scorch}, {@code freezer} and {@code setEntitiesOnFire}, with the original block
 * conversion tables and ranges.
 *
 * <p>1.20.1 mappings: {@code grass/dirt/log/log2/planks/leaves/water/lava/packed_ice/ice} are
 * vanilla; 1.7.10 {@code Blocks.snow} is the full snow block; {@code waste_log},
 * {@code waste_planks}, {@code frozen_*} come from the port's deco slice; 1.7.10 log and leaf
 * metadata families use the {@code minecraft:logs} / {@code minecraft:leaves} tags; 1.7.10
 * {@code stonebrick} covers the four stone brick variants. {@code volcanic_lava_block} is looked
 * up by id because the port has no such block yet; {@code flowing_lava}/{@code flowing_water}
 * are the same blocks as lava/water in 1.20. The potion amplifiers, durations, radii and random
 * shell tests are unchanged; {@code setFire(10)} uses the port's {@code setSecondsOnFire(10)}
 * convention (as in NukeEffects). ScorchLight and snow are not used by these blocks and are not
 * ported. Freezer skips ocelots and cats (1.7.10 EntityOcelot). Asbestos protection requires all
 * four original asbestos armour pieces; only the helmet exists in the port, so the check never
 * grants immunity, matching the original rule.</p>
 */
public final class LegacyThermoExplosion {
    private LegacyThermoExplosion() { }

    private static void set(Level level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 3);
    }

    public static void freeze(Level level, int x, int y, int z, int strength) {
        int r = strength * 2;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int X = xx + x;
            int XX = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int Y = yy + y;
                int YY = XX + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    int Z = zz + z;
                    int ZZ = YY + zz * zz;
                    if (ZZ < r22 + level.random.nextInt(r22 / 2)) freezeDest(level, new BlockPos(X, Y, Z));
                }
            }
        }
    }

    public static void scorch(Level level, int x, int y, int z, int strength) {
        int r = strength * 2;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int X = xx + x;
            int XX = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int Y = yy + y;
                int YY = XX + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    int Z = zz + z;
                    int ZZ = YY + zz * zz;
                    if (ZZ < r22 + level.random.nextInt(r22 / 2)) scorchDest(level, new BlockPos(X, Y, Z));
                }
            }
        }
    }

    private static boolean isStoneBrick(Block block) {
        return block == Blocks.STONE_BRICKS || block == Blocks.MOSSY_STONE_BRICKS
                || block == Blocks.CRACKED_STONE_BRICKS || block == Blocks.CHISELED_STONE_BRICKS;
    }

    public static void freezeDest(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block == Blocks.AIR) return;
        Block volcanic = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "volcanic_lava_block"));
        if (volcanic != null && block == volcanic) set(level, pos, Blocks.COBBLESTONE);
        else if (block == Blocks.GRASS_BLOCK) set(level, pos, DecoRegistration.FROZEN_GRASS.get());
        else if (block == Blocks.DIRT) set(level, pos, DecoRegistration.FROZEN_DIRT.get());
        else if (state.is(BlockTags.LOGS) || block == DecoRegistration.WASTE_LOG.get()) set(level, pos, DecoRegistration.FROZEN_LOG.get());
        else if (state.is(BlockTags.PLANKS) || block == DecoRegistration.WASTE_PLANKS.get()) set(level, pos, DecoRegistration.FROZEN_PLANKS.get());
        else if (block == Blocks.STONE || block == Blocks.COBBLESTONE || isStoneBrick(block)) set(level, pos, Blocks.PACKED_ICE);
        else if (state.is(BlockTags.LEAVES)) set(level, pos, Blocks.SNOW_BLOCK);
        else if (block == Blocks.LAVA) set(level, pos, Blocks.OBSIDIAN);
        else if (block == Blocks.WATER) set(level, pos, Blocks.ICE);
    }

    public static void scorchDest(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block == Blocks.AIR) return;
        if (block == Blocks.GRASS_BLOCK || block == DecoRegistration.FROZEN_GRASS.get()) set(level, pos, Blocks.DIRT);
        else if (block == Blocks.DIRT) set(level, pos, Blocks.NETHERRACK);
        else if (block == DecoRegistration.FROZEN_DIRT.get()) set(level, pos, Blocks.DIRT);
        else if (block == Blocks.NETHERRACK) set(level, pos, Blocks.LAVA);
        else if (state.is(BlockTags.LOGS) || block == DecoRegistration.FROZEN_LOG.get()) set(level, pos, DecoRegistration.WASTE_LOG.get());
        else if (state.is(BlockTags.PLANKS) || block == DecoRegistration.FROZEN_PLANKS.get()) set(level, pos, DecoRegistration.WASTE_PLANKS.get());
        else if (block == Blocks.STONE || block == Blocks.COBBLESTONE || isStoneBrick(block) || block == Blocks.OBSIDIAN) set(level, pos, Blocks.LAVA);
        else if (state.is(BlockTags.LEAVES) || block == Blocks.WATER) set(level, pos, Blocks.AIR);
        else if (block == Blocks.PACKED_ICE) set(level, pos, Blocks.WATER);
        else if (block == Blocks.ICE) set(level, pos, Blocks.AIR);
    }

    public static void freezer(Level level, int x, int y, int z, int bombStartStrength) {
        double wat = bombStartStrength;
        double expanded = bombStartStrength * 2.0D;
        int minX = Mth.floor(x - wat - 1.0D), maxX = Mth.floor(x + wat + 1.0D);
        int minY = Mth.floor(y - wat - 1.0D), maxY = Mth.floor(y + wat + 1.0D);
        int minZ = Mth.floor(z - wat - 1.0D), maxZ = Mth.floor(z + wat + 1.0D);
        List<Entity> list = level.getEntities((Entity) null, new AABB(minX, minY, minZ, maxX, maxY, maxZ));
        for (Entity entity : list) {
            double d4 = Math.sqrt(entity.distanceToSqr(x, y, z)) / expanded;
            if (d4 <= 1.0D) {
                double d5 = entity.getX() - x;
                double d6 = entity.getY() + entity.getEyeHeight() - y;
                double d7 = entity.getZ() - z;
                double d9 = Math.sqrt(d5 * d5 + d6 * d6 + d7 * d7);
                if (d9 < wat && !(entity instanceof Ocelot) && !(entity instanceof Cat) && entity instanceof LivingEntity living) {
                    int ex = (int) entity.getX(), ey = (int) entity.getY(), ez = (int) entity.getZ();
                    for (int a = ex - 2; a < ex + 1; a++) {
                        for (int b = ey; b < ey + 3; b++) {
                            for (int c = ez - 1; c < ez + 2; c++) {
                                level.setBlock(new BlockPos(a, b, c), Blocks.ICE.defaultBlockState(), 3);
                            }
                        }
                    }
                    living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2 * 60 * 20, 4));
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90 * 20, 2));
                    living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 3 * 60 * 20, 2));
                }
            }
        }
    }

    private static boolean checkForAsbestos(Player player) {
        String[] ids = {"asbestos_helmet", "asbestos_plate", "asbestos_legs", "asbestos_boots"};
        net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET};
        for (int i = 0; i < ids.length; i++) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", ids[i]));
            if (item == null || item == Items.AIR) return false;
            if (!player.getItemBySlot(slots[i]).is(item)) return false;
        }
        return true;
    }

    public static void setEntitiesOnFire(Level level, double x, double y, double z, int radius) {
        List<Entity> list = level.getEntities((Entity) null, new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        for (Entity entity : list) {
            if (Math.sqrt(entity.distanceToSqr(x, y, z)) > radius) continue;
            if (entity instanceof Player player && checkForAsbestos(player)) continue;
            if (entity instanceof LivingEntity living) living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 15 * 20, 4));
            entity.setSecondsOnFire(10);
        }
    }
}
