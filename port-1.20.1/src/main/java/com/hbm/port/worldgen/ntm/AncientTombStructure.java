package com.hbm.port.worldgen.ntm;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** {@code AncientTomb.build}: the desert pyramid with the spiral tunnel down to the scrap chamber. */
public final class AncientTombStructure extends Structure {
    public static final Codec<AncientTombStructure> CODEC = simpleCodec(AncientTombStructure::new);

    public AncientTombStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        var random = context.random();
        int surface = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        int yOff = Math.max(surface, 35) - 5;

        // The spikes follow the terrain, so their heights are fixed now and placed per chunk later.
        int spikeCount = 36 + random.nextInt(15);
        double rot = Math.toRadians(360D / spikeCount);
        double vx = 20, vz = 0;
        int[] spikes = new int[spikeCount * 3];
        for (int i = 0; i < spikeCount; i++) {
            double nx = vx * Math.cos(rot) + vz * Math.sin(rot);
            double nz = vz * Math.cos(rot) - vx * Math.sin(rot);
            vx = nx;
            vz = nz;
            double variance = 1D + random.nextDouble() * 0.4D;
            int ix = (int) (x + vx * variance);
            int iz = (int) (z + vz * variance);
            int iy = context.chunkGenerator().getFirstOccupiedHeight(ix, iz, Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(), context.randomState()) - 3;
            spikes[i * 3] = ix;
            spikes[i * 3 + 1] = iy;
            spikes[i * 3 + 2] = iz;
        }
        int seed = random.nextInt();
        BlockPos center = new BlockPos(x, yOff, z);
        return Optional.of(new GenerationStub(center, builder ->
                builder.addPiece(new AncientTombPiece(x, z, yOff, seed, spikes))));
    }

    @Override
    public StructureType<?> type() {
        return NtmStructures.TOMB_TYPE.get();
    }
}
