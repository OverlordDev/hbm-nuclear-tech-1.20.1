package com.hbm.port.explosion;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.explosion.vanillant.ExplosionVNT}: a composable explosion made of one
 * block allocator, one block processor, one entity processor, one player processor and any number
 * of SFX effects. The vanilla compat {@code Explosion} is kept as in the original: the processors
 * fire the Forge detonate event on it, allocators pass it to block resistance queries, and the
 * standard effect sends its affected blocks to clients. The original mutated {@code compat.exploder}
 * and {@code compat.explosionSize} at {@code explode()} time; the 1.20.1 fields are final, so the
 * compat object is rebuilt from the current VNT fields there instead. Processing order is the
 * original one: allocate, entities, blocks, players, then SFX.
 */
public class ExplosionVNT {
    private IBlockAllocator blockAllocator;
    private IEntityProcessor entityProcessor;
    private IBlockProcessor blockProcessor;
    private IPlayerProcessor playerProcessor;
    private IExplosionSFX[] sfx;

    public final Level level;
    public final double posX;
    public final double posY;
    public final double posZ;
    public float size;
    @Nullable public final Entity exploder;

    /** Last allocated block set, kept for tests and SFX; the original exposed it through compat. */
    public Set<BlockPos> affectedBlocks;
    /** Last affected-player knockback map, as in the original compat players map. */
    public Map<Player, Vec3> affectedPlayers;
    /** The vanilla compat explosion, as in the original {@code compat} field. */
    public Explosion compat;

    public ExplosionVNT(Level level, double x, double y, double z, float size) {
        this(level, x, y, z, size, null);
    }

    public ExplosionVNT(Level level, double x, double y, double z, float size, @Nullable Entity exploder) {
        this.level = level;
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.size = size;
        this.exploder = exploder;
        this.compat = new Explosion(level, exploder, x, y, z, size, new ArrayList<>());
    }

    public void explode() {
        // Refresh the compat object from the (public, mutable) VNT fields, as the original
        // copied exploder/size into compat at the top of explode(). (1.20.1 has no getRadius
        // and its compat fields are final, so the object is rebuilt unconditionally.)
        this.compat = new Explosion(level, exploder, posX, posY, posZ, size, new ArrayList<>());
        boolean processBlocks = blockAllocator != null && blockProcessor != null;
        boolean processEntities = entityProcessor != null && playerProcessor != null;

        Set<BlockPos> affected = null;
        Map<Player, Vec3> players = null;

        if (processBlocks) affected = blockAllocator.allocate(this, level, posX, posY, posZ, size);
        this.affectedBlocks = affected;
        if (processBlocks && affected != null) this.compat.getToBlow().addAll(affected);
        if (processEntities) players = entityProcessor.process(this, level, posX, posY, posZ, size);
        this.affectedPlayers = players;
        if (processEntities && players != null) this.compat.getHitPlayers().putAll(players);

        if (processBlocks) blockProcessor.process(this, level, posX, posY, posZ, affected);
        if (processEntities) playerProcessor.process(this, level, posX, posY, posZ, affectedPlayers);

        if (sfx != null) {
            for (IExplosionSFX fx : sfx) {
                fx.doEffect(this, level, posX, posY, posZ, size);
            }
        }
    }

    public ExplosionVNT setBlockAllocator(IBlockAllocator blockAllocator) {
        this.blockAllocator = blockAllocator;
        return this;
    }

    public ExplosionVNT setEntityProcessor(IEntityProcessor entityProcessor) {
        this.entityProcessor = entityProcessor;
        return this;
    }

    public ExplosionVNT setBlockProcessor(IBlockProcessor blockProcessor) {
        this.blockProcessor = blockProcessor;
        return this;
    }

    public ExplosionVNT setPlayerProcessor(IPlayerProcessor playerProcessor) {
        this.playerProcessor = playerProcessor;
        return this;
    }

    public ExplosionVNT setSFX(IExplosionSFX... sfx) {
        this.sfx = sfx;
        return this;
    }

    /** The original {@code makeStandard()} wiring. */
    public ExplosionVNT makeStandard() {
        this.setBlockAllocator(new BlockAllocatorStandard());
        this.setBlockProcessor(new BlockProcessorStandard());
        this.setEntityProcessor(new EntityProcessorStandard());
        this.setPlayerProcessor(new PlayerProcessorStandard());
        this.setSFX(new ExplosionEffectStandard());
        return this;
    }

    /** The original {@code makeAmat()} wiring: 16/32 rays, no drops, double range, 50 radiation. */
    public ExplosionVNT makeAmat() {
        this.setBlockAllocator(new BlockAllocatorStandard(this.size < 15 ? 16 : 32));
        this.setBlockProcessor(new BlockProcessorStandard().setNoDrop());
        this.setEntityProcessor(new EntityProcessorStandard()
                .withRangeMod(2F)
                .withDamageMod(new CustomDamageHandlerAmat(50F)));
        this.setPlayerProcessor(new PlayerProcessorStandard());
        this.setSFX(new ExplosionEffectAmat());
        return this;
    }
}
