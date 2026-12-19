package com.hbm.port.client.placement;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * A throwaway level that lets a block's own placement code run without touching the world.
 * Reads come from a supplied base (an empty world with the clicked block), every block write is
 * recorded instead of applied, and block entities, entities, sounds and ticks are swallowed. The
 * recorded cells are the exact footprint the machine would take, which is how the placement
 * outline stays right for every multiblock without a per-machine footprint table.
 */
final class PlacementPreviewLevel extends Level {
    private final Level real;
    private final Function<BlockPos, BlockState> base;
    private final Map<BlockPos, BlockState> changes = new LinkedHashMap<>();

    PlacementPreviewLevel(Level real, Function<BlockPos, BlockState> base) {
        super((WritableLevelData) real.getLevelData(), real.dimension(), real.registryAccess(), real.dimensionTypeRegistration(),
                real::getProfiler, false, false, 0L, 1_000_000);
        this.real = real;
        this.base = base;
    }

    /** Every position written since the level was made, in write order, with the state it ended with. */
    Map<BlockPos, BlockState> changes() { return this.changes; }

    @Override public BlockState getBlockState(BlockPos pos) {
        BlockState written = this.changes.get(pos);
        return written != null ? written : this.base.apply(pos);
    }

    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }

    @Override public boolean setBlock(BlockPos pos, BlockState state, int flags, int depth) {
        if (isOutsideBuildHeight(pos)) return false;
        this.changes.put(pos.immutable(), state);
        return true;
    }

    @Override public boolean removeBlock(BlockPos pos, boolean moving) { return setBlock(pos, Blocks.AIR.defaultBlockState(), 3); }
    @Override public boolean destroyBlock(BlockPos pos, boolean drop, @Nullable Entity entity, int depth) { return setBlock(pos, Blocks.AIR.defaultBlockState(), 3); }
    @Override @Nullable public BlockEntity getBlockEntity(BlockPos pos) { return null; }
    @Override public void setBlockEntity(BlockEntity entity) { }
    @Override public void removeBlockEntity(BlockPos pos) { }
    @Override public boolean addFreshEntity(Entity entity) { return false; }
    @Override public boolean hasChunkAt(BlockPos pos) { return true; }
    @Override public boolean hasChunk(int x, int z) { return true; }
    @Override public boolean isLoaded(BlockPos pos) { return true; }
    @Override public boolean hasChunksAt(int x0, int y0, int z0, int x1, int y1, int z1) { return true; }
    @Override public void blockUpdated(BlockPos pos, Block block) { }
    @Override public void updateNeighborsAt(BlockPos pos, Block block) { }
    @Override public void neighborChanged(BlockPos pos, Block block, BlockPos from) { }
    @Override public void sendBlockUpdated(BlockPos pos, BlockState old, BlockState now, int flags) { }
    @Override public void playSeededSound(@Nullable Player p, double x, double y, double z, Holder<SoundEvent> s, SoundSource c, float v, float pi, long seed) { }
    @Override public void playSeededSound(@Nullable Player p, Entity e, Holder<SoundEvent> s, SoundSource c, float v, float pi, long seed) { }
    @Override public void addParticle(ParticleOptions o, double x, double y, double z, double a, double b, double c) { }
    @Override public void levelEvent(@Nullable Player p, int type, BlockPos pos, int data) { }
    @Override public void gameEvent(GameEvent event, Vec3 pos, GameEvent.Context context) { }
    @Override public void destroyBlockProgress(int id, BlockPos pos, int progress) { }
    @Override public String gatherChunkSourceStats() { return "preview"; }
    @Override @Nullable public Entity getEntity(int id) { return null; }
    @Override @Nullable public MapItemSavedData getMapData(String name) { return null; }
    @Override public void setMapData(String name, MapItemSavedData data) { }
    @Override public int getFreeMapId() { return 0; }
    @Override public Scoreboard getScoreboard() { return this.real.getScoreboard(); }
    @Override public RecipeManager getRecipeManager() { return this.real.getRecipeManager(); }
    @Override protected LevelEntityGetter<Entity> getEntities() { return null; }
    @Override public ChunkSource getChunkSource() { return this.real.getChunkSource(); }
    @Override public LevelTickAccess<Block> getBlockTicks() { return this.real.getBlockTicks(); }
    @Override public LevelTickAccess<net.minecraft.world.level.material.Fluid> getFluidTicks() { return this.real.getFluidTicks(); }
    @Override public List<? extends Player> players() { return List.of(); }
    @Override public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) { return this.real.getUncachedNoiseBiome(x, y, z); }
    @Override public float getShade(net.minecraft.core.Direction d, boolean shade) { return 1.0F; }
    @Override public FeatureFlagSet enabledFeatures() { return this.real.enabledFeatures(); }
}
