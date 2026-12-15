package com.hbm.port.block.bombs2;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.BombExplosion;
import com.hbm.port.block.bomb.ExplosiveBlock;
import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import com.hbm.port.nuke.NukeConfig;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

abstract class PoweredBomb extends Block implements BombBlock {
    PoweredBomb(float hardness, float resistance) {
        super(Bombs2Registration.iron(hardness, resistance));
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos)) explode(level, pos);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) detonate(server, pos);
        return BombReturnCode.DETONATED;
    }

    abstract void detonate(ServerLevel level, BlockPos pos);

    static void sound(Level level, Vec3 at, String name, float volume, float pitch) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm", "weapon." + name));
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}

final class BombFlameWar extends PoweredBomb {
    BombFlameWar() { super(5, 200); }

    @Override
    void detonate(ServerLevel level, BlockPos pos) {
        level.destroyBlock(pos, false);
        for (int i = 0; i < 150; i++) {
            int x = pos.getX() + level.random.nextInt(51) - 25;
            int y = pos.getY() + level.random.nextInt(11) - 5;
            int z = pos.getZ() + level.random.nextInt(51) - 25;
            BombExplosion.hurtSmooth(level, null, x, y, z, 4, 1, 25, 1);
            sound(level, new Vec3(x, y, z), "explosiontiny", 15, 1);
            level.sendParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0, 0, 0, 0);
        }
        Vec3 c = pos.getCenter();
        BombExplosion.hurtSmooth(level, null, c.x, c.y, c.z, 15, 1, 200, 2);
        BombExplosion.standard(level, null, c.x, c.y, c.z, 15, 32, BombExplosion.DropMode.NONE, false, false, 0);
    }
}

final class ExplosiveCharge extends PoweredBomb implements ExplosiveBlock {
    private final boolean nuclear;

    ExplosiveCharge(boolean nuclear) {
        super(0.1F, 0);
        this.nuclear = nuclear;
    }

    @Override
    void detonate(ServerLevel level, BlockPos pos) {
        Vec3 c = pos.getCenter();
        if (nuclear) {
            level.removeBlock(pos, false);
            level.addFreshEntity(NukeExplosion.statFac(level, NukeConfig.MISSILE_RADIUS, c.x, c.y, c.z));
            NukeTorex.statFacStandard(level, c.x, c.y, c.z, NukeConfig.MISSILE_RADIUS);
        } else {
            level.destroyBlock(pos, false);
            BombExplosion.standard(level, null, c.x, c.y, c.z, 4, 16, BombExplosion.DropMode.ALL, false, false, 0);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 30, 0, 0, 0, 0);
        }
    }

    @Override public boolean dropFromExplosion(Explosion explosion) { return false; }
    @Override public void onBlownUp(Level level, BlockPos pos, BlockState state) { wasExploded(level, pos, null); }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level.isClientSide) return;
        Vec3 c = pos.getCenter();
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, c.x, c.y, c.z,
                explosion == null ? null : explosion.getIndirectSourceEntity(), this);
        entity.fuse = 0;
        level.addFreshEntity(entity);
    }
}
