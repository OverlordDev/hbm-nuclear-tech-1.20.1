package com.hbm.port.block.miscmat;

import com.hbm.port.HbmPort;
import com.hbm.port.block.fluids3.Fluids3Registration;
import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.block.rad2.Rad2Registration;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Explosion bodies of {@code RedBarrel.explodeEntity} ({@code lox_barrel}, {@code taint_barrel}),
 * {@code YellowBarrel.explodeEntity} ({@code vitrified_barrel}), {@code ExplosionThermo.freezer}
 * and {@code ExplosionNukeGeneric.waste}/{@code wasteDest}.
 */
final class BarrelEffects {
    private static final int SCHRAB_ORE_CHANCE = 250;

    private BarrelEffects() { }

    static void explode(MiscBarrel.Kind kind, Level level, double x, double y, double z,
            @Nullable Entity source, RandomSource random) {
        if (level.isClientSide) return;
        int ix = Mth.floor(x), iy = Mth.floor(y), iz = Mth.floor(z);
        switch (kind) {
            case LOX -> {
                level.explode(source, x, y, z, 1F, Level.ExplosionInteraction.NONE);
                freeze(level, ix, iy, iz, 7);
            }
            case TAINT -> {
                level.explode(source, x, y, z, 1F, Level.ExplosionInteraction.NONE);
                Block taint = Rad2Registration.TAINT.get();
                for (int i = 0; i < 100; i++) {
                    int a = ix + random.nextInt(9) - 4;
                    int b = iy + random.nextInt(9) - 4;
                    int c = iz + random.nextInt(9) - 4;
                    BlockPos pos = new BlockPos(a, b, c);
                    if (!level.isInWorldBounds(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isRedstoneConductor(level, pos) && !state.isAir()) {
                        level.setBlock(pos, taint.defaultBlockState()
                                .setValue(BlockStateProperties.AGE_15, random.nextInt(3) + 4), Block.UPDATE_CLIENTS);
                    }
                }
            }
            case RED, PINK -> level.explode(source, x, y, z, 2.5F, true, Level.ExplosionInteraction.TNT);
            case VITRIFIED, YELLOW -> {
                if (random.nextInt(3) == 0) {
                    level.setBlockAndUpdate(new BlockPos(ix, iy, iz),
                            Fluids3Registration.Kind.TOXIC.block.get().defaultBlockState());
                } else {
                    level.explode(source, x, y, z, 12F, true, Level.ExplosionInteraction.TNT);
                }
                waste(level, ix, iy, iz, 35, random);
                BlockState dense = GasesRegistration.GAS_RADON_DENSE.get().defaultBlockState();
                for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) for (int k = -5; k <= 5; k++) {
                    BlockPos pos = new BlockPos(ix + i, iy + j, iz + k);
                    if (random.nextInt(5) == 0 && level.isInWorldBounds(pos) && level.getBlockState(pos).isAir()) {
                        level.setBlockAndUpdate(pos, dense);
                    }
                }
                RadiationData.increment(level, ix, iy, iz, 35F);
            }
        }
    }

    /** {@code ExplosionThermo.freezer}: radius 7 around the block; ice box and three effects. */
    static void freeze(Level level, int x, int y, int z, int strength) {
        double wat = strength;
        double reach = strength * 2D;
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(x - strength - 1, y - strength - 1, z - strength - 1,
                        x + strength + 1, y + strength + 1, z + strength + 1));
        for (LivingEntity entity : entities) {
            if (Math.sqrt(entity.distanceToSqr(x, y, z)) / reach > 1.0D) continue;
            double dx = entity.getX() - x;
            double dy = entity.getY() + entity.getEyeHeight() - y;
            double dz = entity.getZ() - z;
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) >= wat) continue;
            if (entity instanceof Ocelot || entity instanceof Cat) continue;
            int ex = Mth.floor(entity.getX()), ey = Mth.floor(entity.getY()), ez = Mth.floor(entity.getZ());
            for (int a = ex - 2; a < ex + 1; a++) for (int b = ey; b < ey + 3; b++) for (int c = ez - 1; c < ez + 2; c++) {
                BlockPos pos = new BlockPos(a, b, c);
                if (level.isInWorldBounds(pos)) level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            }
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2400, 4));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1800, 2));
            entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 3600, 2));
        }
    }

    /** {@code ExplosionNukeGeneric.waste}: r^2/2 + rand(r^2/10) ellipsoid conversions. */
    static void waste(Level level, int x, int y, int z, int radius, RandomSource random) {
        int r = radius;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int xx2 = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    if (yy2 + zz * zz >= r22 + random.nextInt(r22 / 5)) continue;
                    BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                    if (!level.isInWorldBounds(pos)) continue;
                    if (!level.getBlockState(pos).isAir()) wasteDest(level, pos, random);
                }
            }
        }
    }

    /** {@code ExplosionNukeGeneric.wasteDest}: the original else-if order and rolls. */
    static void wasteDest(Level level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        Block wasteLog = hbm("waste_log");
        if (state.is(BlockTags.WOODEN_DOORS) || block == Blocks.IRON_DOOR) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (block == Blocks.GRASS_BLOCK) {
            replace(level, pos, "waste_earth");
        } else if (block == Blocks.MYCELIUM) {
            replace(level, pos, "waste_mycelium");
        } else if (block == Blocks.SAND || block == Blocks.RED_SAND) {
            if (random.nextInt(20) == 1) replace(level, pos, block == Blocks.SAND ? "waste_trinitite" : "waste_trinitite_red");
        } else if (block == Blocks.CLAY) {
            level.setBlockAndUpdate(pos, Blocks.TERRACOTTA.defaultBlockState());
        } else if (block == Blocks.MOSSY_COBBLESTONE) {
            level.setBlockAndUpdate(pos, Blocks.COAL_ORE.defaultBlockState());
        } else if (block == Blocks.COAL_ORE) {
            int roll = random.nextInt(10);
            if (roll == 1 || roll == 2 || roll == 3) level.setBlockAndUpdate(pos, Blocks.DIAMOND_ORE.defaultBlockState());
            if (roll == 9) level.setBlockAndUpdate(pos, Blocks.EMERALD_ORE.defaultBlockState());
        } else if (state.is(BlockTags.LOGS)) {
            replace(level, pos, "waste_log");
        } else if (block instanceof HugeMushroomBlock) {
            if (allFaces(state)) replace(level, pos, "waste_log");
            else level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (state.getSoundType() == SoundType.WOOD && state.isSolidRender(level, pos) && block != wasteLog) {
            replace(level, pos, "waste_planks");
        } else if (block == hbm("ore_uranium")) {
            replace(level, pos, random.nextInt(SCHRAB_ORE_CHANCE) == 1 ? "ore_schrabidium" : "ore_uranium_scorched");
        } else if (block == hbm("ore_nether_uranium") && block != null) {
            replace(level, pos, random.nextInt(SCHRAB_ORE_CHANCE) == 1 ? "ore_nether_schrabidium" : "ore_nether_uranium_scorched");
        } else if (block == hbm("ore_gneiss_uranium")) {
            replace(level, pos, random.nextInt(SCHRAB_ORE_CHANCE) == 1 ? "ore_gneiss_schrabidium" : "ore_gneiss_uranium_scorched");
        }
    }

    /** 1.7.10 metadata 10 of the huge mushroom blocks: the all-pores state. */
    private static boolean allFaces(BlockState state) {
        return state.getValue(BlockStateProperties.UP) && state.getValue(BlockStateProperties.DOWN)
                && state.getValue(BlockStateProperties.NORTH) && state.getValue(BlockStateProperties.EAST)
                && state.getValue(BlockStateProperties.SOUTH) && state.getValue(BlockStateProperties.WEST);
    }

    private static void replace(Level level, BlockPos pos, String id) {
        Block target = hbm(id);
        if (target != null && target != Blocks.AIR) level.setBlockAndUpdate(pos, target.defaultBlockState());
    }

    @Nullable
    private static Block hbm(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }
}
