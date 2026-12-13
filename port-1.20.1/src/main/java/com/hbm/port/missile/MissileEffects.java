package com.hbm.port.missile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeRegistration;
import com.hbm.port.nuke.NukeTorex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the missile warhead side of {@code ExplosionVNT}: the
 * {@code BlockAllocatorStandard(resolution)} ray cast, the {@code BlockProcessorStandard}
 * (no drops for {@code explodeStandard}), the {@code BlockMutatorFire} pass and the
 * {@code EntityProcessorCross(7.5).withRangeMod(2)} damage formula.
 *
 * <p>Vanilla {@code World.createExplosion} calls (decoy, cluster primary, buster stages) stay
 * vanilla explosions with the original radius and fire flag; 1.20.1 uses the same public entry
 * point, so the block/entity result is the game's own, not a reimplementation.</p>
 */
public final class MissileEffects {
    /** Original {@code ExplosionVNT} entity node distance in {@code explodeStandard}. */
    public static final double NODE_DIST = 7.5D;
    /** Original {@code .withRangeMod(2)} on {@code EntityProcessorCross}. */
    public static final float RANGE_MOD = 2F;

    /** {@code EntityMissileBaseNT.explodeStandard(strength, resolution, fire)}. */
    public static void standard(Level level, double x, double y, double z, float strength, int resolution, boolean fire) {
        explode(level, x, y, z, strength, resolution, fire, false, NODE_DIST, RANGE_MOD, 0F, false);
    }

    /** The original vanilla {@code world.createExplosion(this, x, y, z, strength, fire)}. */
    public static void vanilla(Level level, double x, double y, double z, float strength, boolean fire) {
        level.explode(null, x, y, z, strength, fire, Level.ExplosionInteraction.TNT);
    }

    /** {@code EntityMissileCluster/Strong}: primary vanilla explosion plus the submunition volley. */
    public static void cluster(Level level, double x, double y, double z, float strength, boolean fire,
            int count, float yaw, float pitch) {
        vanilla(level, x, y, z, strength, fire);
        float yawRand = (float) Math.PI * 0.25F;
        float pitchRand = (float) Math.PI * 0.25F;
        for (int i = 0; i < count; i++) {
            ClusterBombEntity bomb = new ClusterBombEntity(level, x, y, z,
                    yaw + (float) (yawRand * level.random.nextGaussian()),
                    pitch + (float) (pitchRand * level.random.nextGaussian()));
            level.addFreshEntity(bomb);
        }
    }

    /** {@code EntityMissileBunkerBuster}: one vanilla explosion per block downwards. */
    public static void buster(Level level, double x, double y, double z, float strength, int count) {
        for (int i = 0; i < count; i++) vanilla(level, x, y - i, z, strength, true);
    }

    /**
     * {@code ExplosionChaos.submunition} / {@code EntityProcessorCrossSmooth(1, 50)}: 7.5F block
     * rays at resolution 16, normal 1/size drops and a fixed 50 damage scaled by distance.
     */
    public static void submunition(Level level, double x, double y, double z) {
        explode(level, x, y, z, 7.5F, 16, false, true, 1D, 1F, 50F, true);
    }

    /** {@code EntityMissileTest}: 50 block sellafield conversion, including the original char curve. */
    public static void sellafield(Level level, double x, double y, double z, int range) {
        int cx = Mth.floor(x), cy = Mth.floor(y), cz = Mth.floor(z);
        for (int dx = -range; dx <= range; dx++) {
            for (int dy = -range; dy <= range; dy++) {
                for (int dz = -range; dz <= range; dz++) {
                    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (distance > range) continue;
                    BlockPos pos = new BlockPos(cx + dx, cy + dy, cz + dz);
                    if (!level.hasChunkAt(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    int charMeta = (int) Mth.clamp(12D - (distance / range) * (distance / range) * 13D, 0D, 12D);
                    if (state.isRedstoneConductor(level, pos)) {
                        if (!state.is(MissileRegistration.SELLAFIELD.get()) || state.getValue(SellafieldBlock.CHAR) < charMeta) {
                            level.setBlockAndUpdate(pos, MissileRegistration.SELLAFIELD.get().defaultBlockState()
                                    .setValue(SellafieldBlock.CHAR, charMeta));
                        }
                    } else {
                        level.removeBlock(pos, false);
                    }
                }
            }
        }
    }

    /** {@code ExplosionChaos.igniteFlammableBlocks}: the original 25 block sphere and r^2/2 test. */
    public static void igniteFlammable(Level level, int x, int y, int z, int bound) {
        int r2 = bound * bound;
        int half = r2 / 2;
        for (int xx = -bound; xx < bound; xx++) {
            int xx2 = xx * xx;
            for (int yy = -bound; yy < bound; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -bound; zz < bound; zz++) {
                    if (yy2 + zz * zz >= half) continue;
                    BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                    if (!level.hasChunkAt(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    BlockPos above = pos.above();
                    if (state.isFlammable(level, pos, Direction.UP) && level.getBlockState(above).isAir()) {
                        level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
                    }
                }
            }
        }
    }

    /** {@code ExplosionChaos.igniteAllBlocks}: fire above every non-air block of the same sphere. */
    public static void igniteAll(Level level, int x, int y, int z, int bound) {
        int r2 = bound * bound;
        int half = r2 / 2;
        for (int xx = -bound; xx < bound; xx++) {
            int xx2 = xx * xx;
            for (int yy = -bound; yy < bound; yy++) {
                int yy2 = xx2 + yy * yy;
                for (int zz = -bound; zz < bound; zz++) {
                    if (yy2 + zz * zz >= half) continue;
                    BlockPos pos = new BlockPos(x + xx, y + yy, z + zz);
                    if (!level.hasChunkAt(pos)) continue;
                    BlockPos above = pos.above();
                    if (level.getBlockState(pos).isAir()) continue;
                    if (level.getBlockState(above).isAir()) level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
                }
            }
        }
    }

    /**
     * {@code EntityMissileDrill}: {@code stages} {@code new ExplosionNT(world, this, x, y - i, z,
     * strength)} explosions with {@code ExAttrib.ERRODE}, i.e. the vanilla-style 16^3 ray grid with
     * the original 0.3 step, the 60% concrete erosion and the plain explosion damage.
     */
    public static void drill(Level level, double x, double y, double z, float strength, int stages) {
        for (int i = 0; i < stages; i++) erode(level, x, y - i, z, strength);
    }

    private static void erode(Level level, double x, double y, double z, float strength) {
        if (level.isClientSide) return;
        Set<BlockPos> affected = allocateErode(level, x, y, z, strength, 16);
        for (BlockPos pos : affected) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            Block eroded = erodeTarget(state);
            boolean erodes = eroded != null && level.random.nextFloat() < 0.6F;
            if (!erodes && level.random.nextFloat() < 1F / strength) {
                Block.dropResources(state, level, pos, level.getBlockEntity(pos));
            }
            level.removeBlock(pos, false);
            if (erodes) level.setBlockAndUpdate(pos, eroded.defaultBlockState());
        }
        damageEntities(level, x, y, z, strength, 0D, 1F, 0F, false);
    }

    /** {@code ExplosionNT.errosion}: the four concrete conversions of the original static map. */
    private static Block erodeTarget(BlockState state) {
        if (state.is(DecoRegistration.CONCRETE.get()) || state.is(DecoRegistration.CONCRETE_SMOOTH.get())
                || state.is(DecoRegistration.BRICK_CONCRETE_BROKEN.get())) {
            return Blocks.GRAVEL;
        }
        if (state.is(DecoRegistration.BRICK_CONCRETE.get())) return DecoRegistration.BRICK_CONCRETE_BROKEN.get();
        return null;
    }

    /** {@code ExplosionNT.doExplosionA} block collection including the {@code ERRODE} extension. */
    private static Set<BlockPos> allocateErode(Level level, double x, double y, double z, float strength, int resolution) {
        Set<BlockPos> affected = new HashSet<>();
        for (int i = 0; i < resolution; i++) {
            for (int j = 0; j < resolution; j++) {
                for (int k = 0; k < resolution; k++) {
                    if (i != 0 && i != resolution - 1 && j != 0 && j != resolution - 1
                            && k != 0 && k != resolution - 1) continue;
                    double d0 = (float) i / (resolution - 1F) * 2F - 1F;
                    double d1 = (float) j / (resolution - 1F) * 2F - 1F;
                    double d2 = (float) k / (resolution - 1F) * 2F - 1F;
                    double length = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
                    if (length == 0D) continue;
                    d0 /= length;
                    d1 /= length;
                    d2 /= length;

                    float power = strength * (0.7F + level.random.nextFloat() * 0.6F);
                    double cx = x, cy = y, cz = z;
                    while (power > 0F) {
                        BlockPos pos = BlockPos.containing(cx, cy, cz);
                        if (!level.isInWorldBounds(pos)) break;
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir()) {
                            power -= (state.getExplosionResistance(level, pos, null) + 0.3F) * 0.3F;
                        }
                        if (!state.isAir() && power > 0F) {
                            affected.add(pos.immutable());
                        } else if (erodeTarget(state) != null) {
                            affected.add(pos.immutable());
                        }
                        cx += d0 * 0.3D;
                        cy += d1 * 0.3D;
                        cz += d2 * 0.3D;
                        power -= 0.3F * 0.75F;
                    }
                }
            }
        }
        return affected;
    }

    /**
     * {@code EntityMissileTier4.EntityMissileNuclear}/{@code EntityMissileMirv}/
     * {@code EntityMissileDoomsday}: spawn the MK5 explosion with the original radius and the
     * original extra fallout, then the standard torex cloud.
     */
    public static void nuke(Level level, double x, double y, double z, float radius, int falloutAdd) {
        NukeExplosion nuke = NukeExplosion.statFac(level, (int) radius, x, y, z);
        if (falloutAdd != 0) nuke.moreFallout(falloutAdd);
        level.addFreshEntity(nuke);
        NukeTorex.statFacStandard(level, x, y, z, radius);
    }

    /**
     * {@code EntityMissileTier4.EntityMissileVolcano}: the original
     * {@code ExplosionLarge.explode(world, x, y, z, 10F, true, true, true)} - a vanilla 10F
     * explosion with fire, then the 3 x 3 x 3 volcanic lava cube with the volcano core in the
     * middle. The cloud/rubble/shrapnel arguments of {@code ExplosionLarge} belong to the unported
     * particle entity set and are not spawned; the custom volcanic fluid is represented by vanilla
     * lava (documented in {@code merge/nuke/NOTES.md}).
     */
    public static void volcano(Level level, double x, double y, double z, float radius) {
        level.explode(null, x, y, z, radius, true, Level.ExplosionInteraction.TNT);
        int bx = Mth.floor(x);
        int by = Mth.floor(y);
        int bz = Mth.floor(z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlockAndUpdate(new BlockPos(bx + dx, by + dy, bz + dz), Blocks.LAVA.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(new BlockPos(bx, by, bz), NukeRegistration.VOLCANO_CORE.get().defaultBlockState());
    }

    /**
     * {@code ExplosionLarge.spawnMissileDebris}: per debris stack a random count in
     * {@code [0, size]} is thrown out, and the rare drop appears with a tenth of that motion on a
     * one in ten roll.
     */
    public static void missileDebris(Level level, double x, double y, double z, Vec3 motion,
            double deviation, List<ItemStack> debris, ItemStack rareDrop) {
        for (ItemStack stack : debris) {
            if (stack == null || stack.isEmpty()) continue;
            int count = level.random.nextInt(stack.getCount() + 1);
            for (int i = 0; i < count; i++) {
                spawnDebrisItem(level, x, y, z, motion, deviation, stack.copy(), 0.85D);
            }
        }
        if (rareDrop != null && !rareDrop.isEmpty() && level.random.nextInt(10) == 0) {
            spawnDebrisItem(level, x, y, z, motion, deviation * 0.1D, rareDrop.copy(), 1D);
        }
    }

    private static void spawnDebrisItem(Level level, double x, double y, double z, Vec3 motion,
            double deviation, ItemStack stack, double scale) {
        ItemEntity item = new ItemEntity(level, x, y, z, stack);
        double mx = (motion.x + level.random.nextGaussian() * deviation) * scale;
        double my = (motion.y + level.random.nextGaussian() * deviation) * scale;
        double mz = (motion.z + level.random.nextGaussian() * deviation) * scale;
        item.setDeltaMovement(mx, my, mz);
        item.setPos(x + mx * 2D, y + my * 2D, z + mz * 2D);
        level.addFreshEntity(item);
    }

    /**
     * The original entity processor formula:
     * {@code (int) ((knockback^2 + knockback) / 2 * 8 * size + 1)} with
     * {@code size = strength * 2 * rangeMod}. Exposed for the contract tests.
     */
    public static float damageAt(float strength, double distanceScaled, double density, float rangeMod) {
        double knockback = (1D - distanceScaled) * density;
        double size = strength * 2D * rangeMod;
        return (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * size + 1D));
    }

    private static void explode(Level level, double x, double y, double z, float strength, int resolution,
            boolean fire, boolean drops, double nodeDist, float rangeMod, float fixedDamage, boolean smooth) {
        if (level.isClientSide) return;
        Set<BlockPos> affected = allocate(level, x, y, z, strength, resolution);
        for (BlockPos pos : affected) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (drops && level.random.nextFloat() < 1F / strength) {
                Block.dropResources(state, level, pos, level.getBlockEntity(pos));
            }
            level.removeBlock(pos, false);
            if (fire) {
                BlockState below = level.getBlockState(pos.below());
                if (level.getBlockState(pos).isAir() && below.isSolidRender(level, pos.below())
                        && level.random.nextInt(3) == 0) {
                    level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
                }
            }
        }
        damageEntities(level, x, y, z, strength, nodeDist, rangeMod, fixedDamage, smooth);
    }

    /** {@code BlockAllocatorStandard}: the original corner-only resolution^3 ray grid. */
    private static Set<BlockPos> allocate(Level level, double x, double y, double z, float strength, int resolution) {
        Set<BlockPos> affected = new HashSet<>();
        if (resolution <= 1) return affected;
        for (int i = 0; i < resolution; i++) {
            for (int j = 0; j < resolution; j++) {
                for (int k = 0; k < resolution; k++) {
                    if (i != 0 && i != resolution - 1 && j != 0 && j != resolution - 1
                            && k != 0 && k != resolution - 1) continue;
                    double d0 = (float) i / (resolution - 1F) * 2F - 1F;
                    double d1 = (float) j / (resolution - 1F) * 2F - 1F;
                    double d2 = (float) k / (resolution - 1F) * 2F - 1F;
                    double length = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
                    if (length == 0D) continue;
                    d0 /= length;
                    d1 /= length;
                    d2 /= length;

                    float power = strength * (0.7F + level.random.nextFloat() * 0.6F);
                    double cx = x, cy = y, cz = z;
                    while (power > 0F) {
                        BlockPos pos = BlockPos.containing(cx, cy, cz);
                        if (!level.isInWorldBounds(pos)) break;
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir()) {
                            power -= (state.getExplosionResistance(level, pos, null) + 0.3F) * 0.3F;
                        }
                        if (power > 0F) affected.add(pos.immutable());
                        cx += d0 * 0.3D;
                        cy += d1 * 0.3D;
                        cz += d2 * 0.3D;
                        power -= 0.3F * 0.75F;
                    }
                }
            }
        }
        return affected;
    }

    /** {@code EntityProcessorCross}: search box strength*2*rangeMod, 7 nodes, density and knockback. */
    private static void damageEntities(Level level, double x, double y, double z, float strength,
            double nodeDist, float rangeMod, float fixedDamage, boolean smooth) {
        double size = strength * 2D * rangeMod;
        AABB box = new AABB(x - size - 1D, y - size - 1D, z - size - 1D,
                x + size + 1D, y + size + 1D, z + size + 1D);
        List<Entity> entities = level.getEntities((Entity) null, box, Entity::isAlive);
        for (Entity entity : entities) {
            AABB bb = entity.getBoundingBox();
            double xDist = bb.minX <= x && bb.maxX >= x ? 0D : Math.min(Math.abs(bb.minX - x), Math.abs(bb.maxX - x));
            double yDist = bb.minY <= y && bb.maxY >= y ? 0D : Math.min(Math.abs(bb.minY - y), Math.abs(bb.maxY - y));
            double zDist = bb.minZ <= z && bb.maxZ >= z ? 0D : Math.min(Math.abs(bb.minZ - z), Math.abs(bb.maxZ - z));
            double distanceScaled = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / size;
            if (distanceScaled > 1D) continue;

            double dx = entity.getX() - x;
            double dy = entity.getY() + entity.getEyeHeight() - y;
            double dz = entity.getZ() - z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance == 0D) continue;

            double density = density(level, x, y, z, entity, nodeDist);
            double knockback = (1D - distanceScaled) * density;
            float damage = smooth
                    ? (density < 0.125D ? 0F : fixedDamage * (float) (1D - distanceScaled))
                    : (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * size + 1D));
            if (damage <= 0F) continue;

            entity.hurt(level.damageSources().explosion(null, null), damage);
            entity.push(dx / distance * knockback, dy / distance * knockback, dz / distance * knockback);
            entity.hurtMarked = true;
        }
    }

    /** Maximum of the original seven {@code getBlockDensity} rays (six axes + the centre). */
    private static double density(Level level, double x, double y, double z, Entity entity, double nodeDist) {
        double density = 0D;
        if (nodeDist > 0D) {
            for (int i = 0; i < 7; i++) {
                Direction dir = i < 6 ? Direction.values()[i] : Direction.UP;
                double nx = x + (i == 6 ? 0D : dir.getStepX() * nodeDist);
                double ny = y + (i == 6 ? 0D : dir.getStepY() * nodeDist);
                double nz = z + (i == 6 ? 0D : dir.getStepZ() * nodeDist);
                density = Math.max(density, blockDensity(level, nx, ny, nz, entity.getBoundingBox()));
            }
        } else {
            density = blockDensity(level, x, y, z, entity.getBoundingBox());
        }
        return density;
    }

    /** 2 x 2 x 2 sample grid of {@code World.getBlockDensity}. */
    private static double blockDensity(Level level, double x, double y, double z, AABB bb) {
        int hits = 0;
        int total = 0;
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                for (int k = 0; k < 2; k++) {
                    double px = bb.minX + (bb.maxX - bb.minX) * (i + 0.5D) / 2D;
                    double py = bb.minY + (bb.maxY - bb.minY) * (j + 0.5D) / 2D;
                    double pz = bb.minZ + (bb.maxZ - bb.minZ) * (k + 0.5D) / 2D;
                    HitResult hit = level.clip(new ClipContext(new Vec3(x, y, z), new Vec3(px, py, pz),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
                    if (hit.getType() == HitResult.Type.MISS) hits++;
                    total++;
                }
            }
        }
        return total == 0 ? 0D : (double) hits / total;
    }

    private MissileEffects() { }
}
