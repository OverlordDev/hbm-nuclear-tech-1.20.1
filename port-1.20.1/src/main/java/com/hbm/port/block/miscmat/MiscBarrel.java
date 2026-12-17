package com.hbm.port.block.miscmat;

import com.hbm.port.radiation.RadiationData;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.Explosion;

/**
 * Port of the {@code RedBarrel(Material.iron, false)} ({@code lox_barrel}, {@code taint_barrel})
 * and {@code YellowBarrel(Material.iron)} ({@code vitrified_barrel}) blocks: hardness 0.5,
 * resistance 2.5, default stone sound, collision and outline (2,0,2)-(14,16,14) in sixteenths,
 * non-occluding. Both classes extend {@code BlockDetonatable(mat, 0, 0, 100, true, false)}:
 * flammability 0, pop fuse 100, detonate on collision, never detonate on shot.
 */
final class MiscBarrel extends Block {
    enum Kind {
        LOX("lox_barrel"), TAINT("taint_barrel"), VITRIFIED("vitrified_barrel"),
        RED("red_barrel"), PINK("pink_barrel"), YELLOW("yellow_barrel");

        final String id;

        Kind(String id) {
            this.id = id;
        }
    }

    private static final VoxelShape SHAPE = Shapes.box(2 / 16D, 0D, 2 / 16D, 14 / 16D, 1D, 14 / 16D);
    final Kind kind;

    MiscBarrel(Kind kind) {
        super(Properties.of().strength(0.5F, 2.5F).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion());
        this.kind = kind;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private boolean radioactive() {
        return kind == Kind.VITRIFIED || kind == Kind.YELLOW;
    }

    /** {@code RedBarrel(mat, true)}: red and pink barrels burn, flammability 15 and fire spread 2. */
    private boolean flammable() {
        return kind == Kind.RED || kind == Kind.PINK;
    }

    @Override
    public int getFlammability(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return flammable() ? 15 : 0;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return flammable() ? 2 : 0;
    }

    /** {@code BlockDetonatable.onNeighborBlockChange}: a flammable barrel next to fire goes off. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (level.isClientSide || !flammable()) return;
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
            if (level.getBlockState(pos.relative(dir)).is(net.minecraft.world.level.block.Blocks.FIRE)) {
                level.removeBlock(pos, false);
                this.wasExploded(level, pos, null);
                return;
            }
        }
    }

    /** {@code YellowBarrel.onBlockAdded}: schedule the 20-tick radiation update. */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && this.radioactive() && !old.is(this)) {
            level.scheduleTick(pos, this, 20);
        }
    }

    /** {@code YellowBarrel.updateTick}: 0.5 radiation for vitrified_barrel, then reschedule in 20 ticks. */
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!this.radioactive()) return;
        RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), kind == Kind.YELLOW ? 5.0F : 0.5F);
        level.scheduleTick(pos, this, 20);
    }

    /** {@code YellowBarrel.randomDisplayTick}: one townaura particle (port: mycelium) above the drum. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!this.radioactive()) return;
        level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + random.nextFloat() * 0.5F + 0.25F,
                pos.getY() + 1.1F, pos.getZ() + random.nextFloat() * 0.5F + 0.25F, 0D, 0D, 0D);
    }

    /**
     * {@code BlockDetonatable.onBlockDestroyedByExplosion}: spawn the primed entity with
     * {@code fuse = nextInt(100) + 50} and {@code detonateOnCollision = true}. The lox and taint
     * barrels inherit it from {@code RedBarrel}; {@code YellowBarrel} only calls super for
     * {@code yellow_barrel}, so vitrified_barrel spawns nothing.
     */
    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level.isClientSide || kind == Kind.VITRIFIED) return;
        PrimedBarrel primed = new PrimedBarrel(MiscMatRegistration.PRIMED.get(), level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, this);
        primed.fuse = level.random.nextInt(100) + 50;
        primed.detonateOnCollision = true;
        level.addFreshEntity(primed);
    }

    /** {@code BlockDetonatable.canDropFromExplosion}: false for all three. */
    @Override
    public boolean dropFromExplosion(Explosion explosion) {
        return false;
    }

    void explodeEntity(Level level, double x, double y, double z, @Nullable Entity source) {
        BarrelEffects.explode(kind, level, x, y, z, source, level.random);
    }
}
