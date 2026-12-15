package com.hbm.port.block.rad2;

import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Port of {@code com.hbm.blocks.bomb.Balefire} ({@code balefire}): the 1.7.10 {@code BlockFire}
 * subclass with hardness 0, resistance 0, light 15, no collision, no drops, no item tool
 * requirement and metadata age 0..15. The original inherits {@code BlockFire}'s block-added,
 * neighbor, placement and particle hooks and replaces {@code updateTick},
 * {@code tryCatchFire}, {@code canNeighborBurn}, {@code getChanceOfNeighborsEncouragingFire},
 * {@code canCatchFire}, entity collision and the client color multiplier.
 *
 * <p>Every tick (scheduled or random, as in 1.7.10 where both call {@code updateTick}) obeys
 * {@code doFireTick}: an unsupported fire is removed; age below 15 schedules another tick after
 * {@code 30 + rand(10)}; a fire without a solid top below and without a flammable neighbor is
 * removed; otherwise, below age 15, it tries to ignite its six neighbors with chances 500 on
 * X/Z and 300 on Y, then scans the 7x7x6 box (x/z -3..3, y -1..4, excluding itself) and either
 * lowers a higher-age balefire to age + 1 or, for air with flammable neighbors, rolls
 * {@code fireLimit = 100 + (iy > y + 1 ? (iy - (y + 1)) * 100 : 0)} against
 * {@code (encouragement + 40 + difficulty * 7) / (age + 30)} with {@code <=}; an ignition places
 * age + 1. Igniting a block uses its Forge flammability; TNT is also primed. Contact sets the
 * entity on fire for 10 seconds and gives living entities radiation for 5 seconds at amplifier
 * 9. The original {@code BlockFire.onBlockAdded} portal creation hook for overworld obsidian
 * frames is not part of this scripted fire and is omitted; the client brightness multiplier
 * {@code 1 - age/30} is applied by {@code Rad2Client}.</p>
 */
final class Balefire extends Block {
    static final IntegerProperty AGE = BlockStateProperties.AGE_15;
    static final int TICK_RATE = 30;

    Balefire(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    private static boolean hasSolidTop(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
    }

    private static boolean flammable(BlockGetter level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).isFlammable(level, pos, face);
    }

    private static boolean canNeighborBurn(BlockGetter level, BlockPos pos) {
        return flammable(level, pos.east(), Direction.WEST)
                || flammable(level, pos.west(), Direction.EAST)
                || flammable(level, pos.below(), Direction.UP)
                || flammable(level, pos.above(), Direction.DOWN)
                || flammable(level, pos.north(), Direction.SOUTH)
                || flammable(level, pos.south(), Direction.NORTH);
    }

    static boolean canPlaceAt(BlockGetter level, BlockPos pos) {
        return hasSolidTop(level, pos.below()) || canNeighborBurn(level, pos);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canPlaceAt(level, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level.isClientSide) return;
        if (!hasSolidTop(level, pos.below()) && !canNeighborBurn(level, pos)) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, this, TICK_RATE + level.random.nextInt(10));
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
            boolean moving) {
        if (level.isClientSide) return;
        if (!hasSolidTop(level, pos.below()) && !canNeighborBurn(level, pos)) level.removeBlock(pos, false);
    }

    private static int chanceToEncourageFire(BlockGetter level, BlockPos pos, Direction face) {
        return level.getBlockState(pos).getFireSpreadSpeed(level, pos, face);
    }

    private static int getChanceOfNeighborsEncouragingFire(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) return 0;
        int spread = 0;
        spread = Math.max(spread, chanceToEncourageFire(level, pos.east(), Direction.WEST));
        spread = Math.max(spread, chanceToEncourageFire(level, pos.west(), Direction.EAST));
        spread = Math.max(spread, chanceToEncourageFire(level, pos.below(), Direction.UP));
        spread = Math.max(spread, chanceToEncourageFire(level, pos.above(), Direction.DOWN));
        spread = Math.max(spread, chanceToEncourageFire(level, pos.north(), Direction.SOUTH));
        spread = Math.max(spread, chanceToEncourageFire(level, pos.south(), Direction.NORTH));
        return spread;
    }

    private void tryCatchFire(Level level, BlockPos pos, int chance, RandomSource random, int fireMetadata,
            Direction face) {
        BlockState target = level.getBlockState(pos);
        int flammability = target.getFlammability(level, pos, face);
        if (random.nextInt(chance) < flammability) {
            boolean tnt = target.is(Blocks.TNT);
            BlockState fire = defaultBlockState().setValue(AGE, fireMetadata + 1);
            if (tnt) target.onCaughtFire(level, pos, face, null);
            level.setBlock(pos, fire, 3);
        }
    }

    private void fireTick(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;
        if (!canPlaceAt(level, pos)) {
            level.removeBlock(pos, false);
            return;
        }
        int meta = state.getValue(AGE);
        if (meta < 15) level.scheduleTick(pos, this, TICK_RATE + random.nextInt(10));
        if (!canNeighborBurn(level, pos) && !hasSolidTop(level, pos.below())) {
            level.removeBlock(pos, false);
            return;
        }
        if (meta >= 15) return;
        tryCatchFire(level, pos.east(), 500, random, meta, Direction.WEST);
        tryCatchFire(level, pos.west(), 500, random, meta, Direction.EAST);
        tryCatchFire(level, pos.below(), 300, random, meta, Direction.UP);
        tryCatchFire(level, pos.above(), 300, random, meta, Direction.DOWN);
        tryCatchFire(level, pos.north(), 500, random, meta, Direction.SOUTH);
        tryCatchFire(level, pos.south(), 500, random, meta, Direction.NORTH);
        int h = 3;
        int difficulty = level.getDifficulty().getId();
        for (int ix = pos.getX() - h; ix <= pos.getX() + h; ix++) {
            for (int iz = pos.getZ() - h; iz <= pos.getZ() + h; iz++) {
                for (int iy = pos.getY() - 1; iy <= pos.getY() + 4; iy++) {
                    if (ix == pos.getX() && iy == pos.getY() && iz == pos.getZ()) continue;
                    int fireLimit = 100;
                    if (iy > pos.getY() + 1) fireLimit += (iy - (pos.getY() + 1)) * 100;
                    BlockPos target = new BlockPos(ix, iy, iz);
                    BlockState targetState = level.getBlockState(target);
                    if (targetState.is(this) && targetState.getValue(AGE) > meta + 1) {
                        level.setBlock(target, defaultBlockState().setValue(AGE, meta + 1), 3);
                        continue;
                    }
                    int neighborFireChance = getChanceOfNeighborsEncouragingFire(level, target);
                    if (neighborFireChance > 0) {
                        int adjusted = (neighborFireChance + 40 + difficulty * 7) / (meta + 30);
                        if (adjusted > 0 && random.nextInt(fireLimit) <= adjusted) {
                            level.setBlock(target, defaultBlockState().setValue(AGE, meta + 1), 3);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        fireTick(level, pos, state, random);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        fireTick(level, pos, state, random);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.setSecondsOnFire(10);
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 5 * 20, 9));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1F + random.nextFloat(),
                    random.nextFloat() * 0.7F + 0.3F, false);
        }
        boolean solidBelow = hasSolidTop(level, pos.below());
        boolean flammableBelow = level.getBlockState(pos.below()).isFlammable(level, pos.below(), Direction.UP);
        if (!solidBelow && !flammableBelow) {
            smokeNextTo(level, pos, pos.west(), Direction.EAST, random);
            smokeNextTo(level, pos, pos.east(), Direction.WEST, random);
            smokeNextTo(level, pos, pos.north(), Direction.SOUTH, random);
            smokeNextTo(level, pos, pos.south(), Direction.NORTH, random);
            smokeNextTo(level, pos, pos.below(), Direction.UP, random);
        } else {
            for (int i = 0; i < 3; i++) {
                double x = pos.getX() + random.nextDouble();
                double y = pos.getY() + random.nextDouble() * 0.5D + 0.5D;
                double z = pos.getZ() + random.nextDouble();
                level.addParticle(ParticleTypes.SMOKE, x, y, z, 0D, 0D, 0D);
            }
        }
    }

    private static void smokeNextTo(Level level, BlockPos pos, BlockPos neighbor, Direction face,
            RandomSource random) {
        if (level.getBlockState(neighbor).getFireSpreadSpeed(level, neighbor, face) <= 0) return;
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + random.nextDouble() + (face == Direction.WEST ? 1D : 0D)
                    - (face == Direction.EAST ? 0.1D : 0D);
            double y = pos.getY() + random.nextDouble() + (face == Direction.DOWN ? 1D : 0D)
                    - (face == Direction.UP ? 0.1D : 0D);
            double z = pos.getZ() + random.nextDouble() + (face == Direction.NORTH ? 1D : 0D)
                    - (face == Direction.SOUTH ? 0.1D : 0D);
            level.addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, 0D, 0D, 0D);
        }
    }
}
