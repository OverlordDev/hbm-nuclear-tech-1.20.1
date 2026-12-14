package com.hbm.port.block.bomb.multi;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns8Registration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The effects half of {@code BlockBombMulti.igniteTestBomb} - the part that runs after the six
 * slots are cleared and the block is set to air. The original body, in order:
 *
 * <ol>
 *   <li>{@code ExplosionLarge.explode(world, x, y, z, explosionValue, true, true, true)} - a vanilla
 *       {@code world.createExplosion(null, x, y, z, explosionValue, true)} at the block corner
 *       (not the centre) plus smoke, rubble and shrapnel;</li>
 *   <li>{@code ExplosionChaos.cluster(world, x + 0.5, y + 0.5, z + 0.5, clusterCount, 0, PI/2,
 *       2*PI, PI/8, 0.375F)} - {@code clusterCount} MK4 submunition bullets with the
 *       {@code XFactoryCatapult.cluster_submunition} config (50 damage, no spread);</li>
 *   <li>{@code ExplosionChaos.igniteAllBlocks(world, x, y, z, fireRadius)} - fire above every
 *       non-air block in the {@code r^2/2} sphere;</li>
 *   <li>{@code ExplosionNukeGeneric.wasteNoSchrab(world, x, y, z, poisonRadius)} - the poison
 *       waste conversion sphere;</li>
 *   <li>{@code EntityMist} with {@code Fluids.CHLORINE}, positioned at {@code x+0.5, y+0.5, z+0.5},
 *       {@code setArea(gasCloud * 15F / 50F, gasCloud * 7.5F / 50F)}, default 150 tick
 *       duration.</li>
 * </ol>
 *
 * <p>1.20.1 substitutions: the vanilla explosion is {@link Level#explode}; the cloud/rubble/
 * shrapnel spawners of {@code ExplosionLarge} have no ported particle or entity equivalents
 * ({@code EntityRubble}/{@code EntityShrapnel} do not exist in this port), so only the explosion
 * itself is kept. The cluster bullets reuse the ported {@link BulletMK4Entity} and
 * {@link Guns8Registration#CLUSTER_SUBMUNITION}. {@code wasteDestNoSchrab}'s sand-to-trinitite
 * roll is skipped because {@code waste_trinitite}/{@code waste_trinitite_red} are not registered
 * in this port; every other branch maps to the ported Deco blocks.</p>
 *
 * <p>{@link #detonate} returns the payload and the entities it spawned so the caller can inspect
 * them; the block ignores the return value. {@link #igniteAllBlocks} and {@link #wasteNoSchrab}
 * are public so the contract tests can pin their exact spheres without a live explosion.</p>
 */
public final class BombMultiEffects {
    /** {@code XFactoryCatapult.cluster_submunition} base damage: 50F. */
    public static final float CLUSTER_SUBMUNITION_DAMAGE = 50F;
    /** {@code ExplosionChaos.cluster} arguments used by {@code BlockBombMulti}. */
    public static final float CLUSTER_YAW = 0F;
    public static final float CLUSTER_PITCH = (float) (Math.PI * 0.5D);
    public static final float CLUSTER_YAW_RAND = (float) (Math.PI * 2D);
    public static final float CLUSTER_PITCH_RAND = (float) (Math.PI * 0.125D);
    public static final float CLUSTER_SPEED = 0.375F;
    /** {@code EntityMist} default {@code maxAge}: 150. */
    public static final int MIST_DURATION = 150;

    /** The entities and numbers of one {@code igniteTestBomb} call. */
    public record Detonation(BombMultiLogic.Payload payload, List<BulletMK4Entity> cluster,
            List<ChlorineMistEntity> mist) { }

    private BombMultiEffects() { }

    /** {@code igniteTestBomb} after the slot clear and block removal. */
    public static Detonation detonate(Level level, int x, int y, int z, BombMultiLogic.Payload payload) {
        List<BulletMK4Entity> cluster = new ArrayList<>();
        List<ChlorineMistEntity> mist = new ArrayList<>();
        if (level.isClientSide) return new Detonation(payload, cluster, mist);

        // ExplosionLarge.explode(world, x, y, z, explosionValue, true, true, true):
        // world.createExplosion(null, x, y, z, explosionValue, true) at the integer block corner.
        level.explode(null, x, y, z, payload.explosionValue(), true, Level.ExplosionInteraction.TNT);

        if (payload.clusterCount() > 0) {
            cluster(level, x + 0.5D, y + 0.5D, z + 0.5D, payload.clusterCount(), CLUSTER_YAW, CLUSTER_PITCH,
                    CLUSTER_YAW_RAND, CLUSTER_PITCH_RAND, CLUSTER_SPEED, cluster);
        }
        if (payload.fireRadius() > 0) {
            igniteAllBlocks(level, x, y, z, payload.fireRadius());
        }
        if (payload.poisonRadius() > 0) {
            wasteNoSchrab(level, x, y, z, payload.poisonRadius());
        }
        if (payload.gasCloud() > 0) {
            ChlorineMistEntity cloud = new ChlorineMistEntity(
                    BombMultiRegistration.CHLORINE_MIST.get(), level);
            cloud.setPos(x + 0.5D, y + 0.5D, z + 0.5D);
            cloud.setArea(mistWidth(payload.gasCloud()), mistHeight(payload.gasCloud()));
            cloud.setDuration(MIST_DURATION);
            level.addFreshEntity(cloud);
            mist.add(cloud);
        }
        return new Detonation(payload, cluster, mist);
    }

    /** {@code gasCloud * 15F / 50F}: 15 for 50 gas, 30 for 100. */
    public static float mistWidth(int gasCloud) {
        return gasCloud * 15F / 50F;
    }

    /** {@code gasCloud * 7.5F / 50F}: 7.5 for 50 gas, 15 for 100. */
    public static float mistHeight(int gasCloud) {
        return gasCloud * 7.5F / 50F;
    }

    /**
     * {@code ExplosionChaos.cluster}: {@code count} MK4 bullets at {@code (x, y, z)}, each with
     * {@code yaw + yawRand * gaussian} and {@code pitch + pitchRand * gaussian}, then moved by
     * {@code speed} on all three axes.
     */
    public static void cluster(Level level, double x, double y, double z, int count, float yaw,
            float pitch, float yawRand, float pitchRand, float speed, List<BulletMK4Entity> out) {
        for (int i = 0; i < count; i++) {
            BulletMK4Entity bullet = new BulletMK4Entity(level, Guns8Registration.CLUSTER_SUBMUNITION,
                    CLUSTER_SUBMUNITION_DAMAGE, 0F, yaw + (float) (yawRand * level.random.nextGaussian()),
                    pitch + (float) (pitchRand * level.random.nextGaussian()));
            bullet.setPos(x, y, z);
            bullet.setDeltaMovement(bullet.getDeltaMovement().scale(speed));
            level.addFreshEntity(bullet);
            out.add(bullet);
        }
    }

    /**
     * {@code ExplosionChaos.igniteAllBlocks}: for every block in the {@code r^2/2} sphere, if the
     * block itself is non-air and the block above is air or a snow layer, set that block above to
     * fire.
     */
    public static void igniteAllBlocks(Level level, int x, int y, int z, int bound) {
        int r2 = bound * bound;
        int r22 = r2 / 2;
        for (int xx = -bound; xx < bound; xx++) {
            int xx2 = xx * xx;
            for (int yy = -bound; yy < bound; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -bound; zz < bound; zz++) {
                    if (yy2 + zz * zz >= r22) continue;
                    BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                    if (!level.isInWorldBounds(pos)) continue;
                    BlockPos above = pos.above();
                    if (!level.isInWorldBounds(above)) continue;
                    BlockState aboveState = level.getBlockState(above);
                    if ((aboveState.isAir() || aboveState.is(Blocks.SNOW))
                            && !level.getBlockState(pos).isAir()) {
                        level.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
                    }
                }
            }
        }
    }

    /**
     * {@code ExplosionNukeGeneric.wasteNoSchrab}: for every block in the
     * {@code r^2/2 + rand(r^2/10)} sphere (the original {@code r22 + rand.nextInt(r22 / 5)} with
     * {@code r22 = r*r/2}), convert non-air blocks with {@link #wasteDestNoSchrab}.
     */
    public static void wasteNoSchrab(Level level, int x, int y, int z, int radius) {
        int r = radius;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int xx2 = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    if (yy2 + zz * zz < r22 + level.random.nextInt(r22 / 5)) {
                        BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                        if (!level.isInWorldBounds(pos)) continue;
                        if (!level.getBlockState(pos).isAir()) wasteDestNoSchrab(level, pos);
                    }
                }
            }
        }
    }

    /** {@code ExplosionNukeGeneric.wasteDestNoSchrab}: the original else-if chain. */
    public static void wasteDestNoSchrab(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (block == Blocks.GLASS || block instanceof StainedGlassBlock || state.is(BlockTags.WOODEN_DOORS)
                || block == Blocks.IRON_DOOR || state.is(BlockTags.LEAVES)) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        } else if (block == Blocks.GRASS_BLOCK) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
        } else if (block == Blocks.MYCELIUM) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_MYCELIUM.get().defaultBlockState());
        } else if (block == Blocks.SAND || block == Blocks.RED_SAND) {
            /* The original 1-in-20 roll turned sand into waste_trinitite / waste_trinitite_red;
               neither block is registered in this port, so sand is left unchanged. */
        } else if (block == Blocks.CLAY) {
            level.setBlockAndUpdate(pos, Blocks.TERRACOTTA.defaultBlockState());
        } else if (block == Blocks.MOSSY_COBBLESTONE) {
            level.setBlockAndUpdate(pos, Blocks.COAL_ORE.defaultBlockState());
        } else if (block == Blocks.COAL_ORE) {
            int roll = level.random.nextInt(30);
            if (roll == 1 || roll == 2 || roll == 3) {
                level.setBlockAndUpdate(pos, Blocks.DIAMOND_ORE.defaultBlockState());
            } else if (roll == 29) {
                level.setBlockAndUpdate(pos, Blocks.EMERALD_ORE.defaultBlockState());
            }
        } else if (state.is(BlockTags.LOGS)) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_LOG.get().defaultBlockState());
        } else if (state.is(BlockTags.PLANKS)) {
            level.setBlockAndUpdate(pos, DecoRegistration.WASTE_PLANKS.get().defaultBlockState());
        } else if (block instanceof HugeMushroomBlock) {
            if (allMushroomFacesPresent(state)) {
                level.setBlockAndUpdate(pos, DecoRegistration.WASTE_LOG.get().defaultBlockState());
            } else {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** 1.7.10 metadata 10 of the huge mushroom blocks (the all-pores cap state). */
    private static boolean allMushroomFacesPresent(BlockState state) {
        return state.getValue(BlockStateProperties.UP) && state.getValue(BlockStateProperties.DOWN)
                && state.getValue(BlockStateProperties.NORTH) && state.getValue(BlockStateProperties.EAST)
                && state.getValue(BlockStateProperties.SOUTH) && state.getValue(BlockStateProperties.WEST);
    }
}
