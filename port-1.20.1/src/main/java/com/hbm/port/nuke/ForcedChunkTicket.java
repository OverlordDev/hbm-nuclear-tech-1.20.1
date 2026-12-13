package com.hbm.port.nuke;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Replacement for the single {@code ForgeChunkManager} entity ticket of
 * {@code EntityExplosionChunkloading}. 1.20.1 has no per-entity chunk ticket API, so the one chunk
 * the original forced (the entity's own center chunk) is held with
 * {@link ServerLevel#setChunkForced} and released when the owner is removed.
 */
final class ForcedChunkTicket {
    private final Entity owner;
    private int chunkX;
    private int chunkZ;
    private boolean forced;

    ForcedChunkTicket(Entity owner) {
        this.owner = owner;
    }

    /** {@code IChunkLoader.loadChunk}: only the first chunk is ever loaded, like the original. */
    void load(int chunkX, int chunkZ) {
        if (this.forced) return;
        if (!(this.owner.level() instanceof ServerLevel server)) return;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.forced = server.setChunkForced(chunkX, chunkZ, true);
    }

    /** {@code IChunkLoader.clearChunkLoader}. */
    void clear() {
        if (this.forced && this.owner.level() instanceof ServerLevel server) {
            server.setChunkForced(this.chunkX, this.chunkZ, false);
        }
        this.forced = false;
    }
}
