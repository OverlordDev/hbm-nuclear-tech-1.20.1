package com.hbm.port.block.bombs2;

import com.hbm.port.block.bomb.BombExplosion;
import com.hbm.port.block.bomb.ExplosiveTntBlock;
import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.nuke.NukeEffects;
import com.hbm.port.radiation.RadiationData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class BlockFissureBomb extends ExplosiveTntBlock {
    BlockFissureBomb() { super(Properties.of().strength(0, 0).sound(SoundType.GRASS), 20, true); }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (projectile instanceof AbstractArrow) super.onProjectileHit(level, state, hit, projectile);
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.DEFUSER) return super.onToolUse(level, player, pos, side, x, y, z, tool);
        if (!level.isClientSide) level.destroyBlock(pos, true);
        return true;
    }

    @Override
    public void explodeEntity(Level level, double x, double y, double z, PrimedExplosiveEntity entity) {
        if (!(level instanceof ServerLevel server)) return;
        Vec3 center = new Vec3(x, y, z);
        PoweredBomb.sound(level, center, "mukeexplosion", 15, 1);
        Bombs2Registration.mushroom(server, center.add(0, 0.5, 0), false);
        for (int i = 0; i < 25; i++) Shrapnel.spawn(server, center);
        BombExplosion.standard(level, null, x, y, z, blastRadius(), 64, BombExplosion.DropMode.NONE, false, true, 0);
        NukeEffects.dealDamage(level, x, y, z, 55);
        BlockPos pos = BlockPos.containing(center);
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            int d = Math.abs(i) + Math.abs(j);
            if (d < 4) RadiationData.increment(level, pos.getX() + i * 16, pos.getY(), pos.getZ() + j * 16, 50 / (d + 1));
        }
        convert(level, pos);
    }

    /**
     * Port of {@code BlockFissureBomb.explodeEntity}'s 11 x 11 x 11 block conversion:
     * {@code ore_bedrock} becomes {@code ore_volcano} and {@code ore_bedrock_oil} becomes
     * vanilla bedrock. The original crater metadata branch reads {@code BiomeGenCraterBase},
     * which the port does not have, so the vent is placed in its default
     * {@code crater=false} state; the lava type branch is preserved through the block state.
     */
    public void convert(Level level, BlockPos pos) {
        Block ore = lookup("ore_bedrock");
        Block oil = lookup("ore_bedrock_oil");
        Block vent = lookup("ore_volcano");
        if (ore == null && oil == null) return;
        for (BlockPos cursor : BlockPos.betweenClosed(pos.offset(-5, -5, -5), pos.offset(5, 5, 5))) {
            Block block = level.getBlockState(cursor).getBlock();
            if (block == ore && vent != null) level.setBlockAndUpdate(cursor, vent.defaultBlockState());
            if (block == oil) level.setBlockAndUpdate(cursor, Blocks.BEDROCK.defaultBlockState());
        }
    }

    private Block lookup(String name) {
        ResourceLocation id = new ResourceLocation("hbm", name);
        return ForgeRegistries.BLOCKS.containsKey(id) ? ForgeRegistries.BLOCKS.getValue(id) : null;
    }
}

final class Shrapnel extends ThrowableProjectile {
    private boolean trail;

    Shrapnel(EntityType<? extends Shrapnel> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData() { }

    static void spawn(ServerLevel level, Vec3 center) {
        Shrapnel shard = new Shrapnel(Bombs2Registration.SHRAPNEL.get(), level);
        shard.setPos(center);
        var random = level.random;
        double dy = (random.nextFloat() * 0.5 + 0.5) * (1 + 25 / (15 + random.nextInt(21))) + random.nextFloat() / 50 * 25;
        shard.setDeltaMovement(random.nextGaussian(), dy, random.nextGaussian());
        shard.trail = random.nextInt(3) == 0;
        level.addFreshEntity(shard);
    }

    @Override public void tick() {
        super.tick();
        if (trail && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
    }

    @Override protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        if (hit instanceof EntityHitResult target) target.getEntity().hurt(damageSources().thrown(this, null), 15);
        if (tickCount > 5) {
            server.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 5, 0, 0, 0, 0);
            discard();
        }
    }
}
