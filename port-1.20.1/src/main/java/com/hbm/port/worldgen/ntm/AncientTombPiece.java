package com.hbm.port.worldgen.ntm;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code AncientTomb.build}. All terrain dependent numbers (surface height, spike heights) are
 * fixed when the structure starts; every chunk then replays the same steps clipped to its own box, so
 * the result does not depend on which chunk finishes first.
 */
public final class AncientTombPiece extends StructurePiece {
    private static final int CHAMBER_Y = 20;
    private final int cx;
    private final int cz;
    private final int yOff;
    private final int seed;
    private final int[] spikes;

    public AncientTombPiece(int cx, int cz, int yOff, int seed, int[] spikes) {
        super(NtmStructures.TOMB_PIECE.get(), 0, new BoundingBox(cx - 32, -64, cz - 32, cx + 32, 319, cz + 32));
        this.cx = cx;
        this.cz = cz;
        this.yOff = yOff;
        this.seed = seed;
        this.spikes = spikes;
    }

    public AncientTombPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(NtmStructures.TOMB_PIECE.get(), tag);
        this.cx = tag.getInt("Cx");
        this.cz = tag.getInt("Cz");
        this.yOff = tag.getInt("YOff");
        this.seed = tag.getInt("Seed");
        this.spikes = tag.getIntArray("Spikes");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("Cx", cx);
        tag.putInt("Cz", cz);
        tag.putInt("YOff", yOff);
        tag.putInt("Seed", seed);
        tag.putIntArray("Spikes", spikes);
    }

    private static Block hbm(String id) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
        return block == null || block == Blocks.AIR ? Blocks.STONE_BRICKS : block;
    }

    private static final class Ctx {
        final WorldGenLevel level;
        final BoundingBox box;
        final int seed;

        Ctx(WorldGenLevel level, BoundingBox box, int seed) {
            this.level = level;
            this.box = box;
            this.seed = seed;
        }

        boolean inside(int x, int y, int z) {
            return box.isInside(new BlockPos(x, y, z)) && y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight();
        }

        void set(int x, int y, int z, BlockState state) {
            if (inside(x, y, z)) level.setBlock(new BlockPos(x, y, z), state, 2);
        }

        /** The brick_concrete / broken / cracked list, rolled once per cell from a position hash. */
        BlockState concrete(int x, int y, int z) {
            RandomSource random = RandomSource.create(seed * 31L + x * 73856093L + y * 19349663L + z * 83492791L);
            return switch (random.nextInt(3)) {
                case 0 -> hbm("brick_concrete").defaultBlockState();
                case 1 -> hbm("brick_concrete_broken").defaultBlockState();
                default -> hbm("brick_concrete_cracked").defaultBlockState();
            };
        }

        void box(int x, int y, int z, int sx, int sy, int sz, BlockState state) {
            for (int i = x; i < x + sx; i++)
                for (int j = y; j < y + sy; j++)
                    for (int k = z; k < z + sz; k++) set(i, j, k, state);
        }

        void concreteBox(int x, int y, int z, int sx, int sy, int sz) {
            for (int i = x; i < x + sx; i++)
                for (int j = y; j < y + sy; j++)
                    for (int k = z; k < z + sz; k++) set(i, j, k, concrete(i, j, k));
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Ctx c = new Ctx(level, chunkBox, seed);
        int x = cx, z = cz, y = CHAMBER_Y;
        BlockState reinforcedStone = hbm("reinforced_stone").defaultBlockState();
        BlockState smooth = hbm("concrete_smooth").defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState radon = hbm("gas_radon_tomb").defaultBlockState();

        // Pyramid
        int pySize = 15;
        for (int iy = pySize; iy > 0; iy--) {
            int range = pySize - iy;
            for (int ix = -range; ix <= range; ix++) {
                for (int iz = -range; iz <= range; iz++) {
                    boolean edgeX = ix <= -range + 1 || ix >= range - 1;
                    boolean edgeZ = iz <= -range + 1 || iz >= range - 1;
                    if (edgeX && edgeZ) c.set(x + ix, yOff + iy, z + iz, reinforcedStone);
                    else if (iy == 1) c.set(x + ix, yOff + iy, z + iz, smooth);
                    else if (edgeX || edgeZ) c.set(x + ix, yOff + iy, z + iz, smooth);
                    else c.set(x + ix, yOff + iy, z + iz, air);
                }
            }
        }
        c.concreteBox(x - 2, yOff + 2, z - 2, 5, 4, 5);
        BlockState marked = hbm("brick_concrete_marked").defaultBlockState();
        c.set(x + 2, yOff + 3, z, marked);
        c.set(x - 2, yOff + 3, z, marked);
        c.set(x, yOff + 3, z + 2, marked);
        c.set(x, yOff + 3, z - 2, marked);
        BlockState pillar = hbm("concrete_pillar").defaultBlockState();
        if (pillar.hasProperty(RotatedPillarBlock.AXIS)) pillar = pillar.setValue(RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Y);
        for (int sx : new int[]{5, -5}) for (int sz : new int[]{5, -5}) c.box(x + sx, yOff + 2, z + sz, 1, 7, 1, pillar);

        // Spikes
        BlockState steel = hbm("deco_steel").defaultBlockState();
        for (int i = 0; i + 2 < spikes.length; i += 3) {
            for (int j = spikes[i + 1]; j < spikes[i + 1] + 7; j++) c.set(spikes[i], j, spikes[i + 2], steel);
        }

        // Spiral tunnel
        Predicate<BlockState> keep = s -> s.isAir() || s.is(radon.getBlock()) || s.is(hbm("concrete").defaultBlockState().getBlock())
                || s.is(smooth.getBlock()) || s.is(hbm("brick_concrete").defaultBlockState().getBlock())
                || s.is(hbm("brick_concrete_cracked").defaultBlockState().getBlock())
                || s.is(hbm("brick_concrete_broken").defaultBlockState().getBlock());
        double sx = 10, sz = 0;
        double sRot = Math.toRadians(360D / 32D);
        for (int i = y - 1; i < yOff + 2; i++) {
            int ix = (int) Math.floor(sx);
            int iz = (int) Math.floor(sz);
            int h = i < yOff ? 3 : 2;
            c.box(x + ix - 1, i, z + iz - 1, 3, h, 3, i > 40 ? air : radon);
            for (int dx = x + ix - 2; dx < x + ix + 3; dx++)
                for (int dy = i - 1; dy < i + 4; dy++)
                    for (int dz = z + iz - 2; dz < z + iz + 3; dz++) {
                        if (!c.inside(dx, dy, dz)) continue;
                        if (!keep.test(level.getBlockState(new BlockPos(dx, dy, dz)))) c.set(dx, dy, dz, c.concrete(dx, dy, dz));
                    }
            double nx = sx * Math.cos(sRot) + sz * Math.sin(sRot);
            double nz = sz * Math.cos(sRot) - sx * Math.sin(sRot);
            sx = nx;
            sz = nz;
        }
        for (int dx = x + 4; dx < x + 8; dx++)
            for (int dy = y - 1; dy < y + 4; dy++)
                for (int dz = z - 2; dz < z + 3; dz++) {
                    if (!c.inside(dx, dy, dz)) continue;
                    if (!keep.test(level.getBlockState(new BlockPos(dx, dy, dz)))) c.set(dx, dy, dz, c.concrete(dx, dy, dz));
                }

        // Tomb chamber
        int size = 5, cladding = size - 1, core = size - 2;
        int dimOuter = size * 2 + 1, dimInner = cladding * 2 + 1, dimCore = core * 2 + 1;
        c.concreteBox(x - size, y - size, z - size, 1, dimOuter, dimOuter);
        c.concreteBox(x - size, y - size, z - size, dimOuter, 1, dimOuter);
        c.concreteBox(x - size, y - size, z - size, dimOuter, dimOuter, 1);
        c.concreteBox(x + size, y - size, z - size, 1, dimOuter, dimOuter);
        c.concreteBox(x - size, y + size, z - size, dimOuter, 1, dimOuter);
        c.concreteBox(x - size, y - size, z + size, dimOuter, dimOuter, 1);
        BlockState obsidian = hbm("brick_obsidian").defaultBlockState();
        c.box(x - cladding, y - cladding, z - cladding, 1, dimInner, dimInner, obsidian);
        c.box(x - cladding, y - cladding, z - cladding, dimInner, 1, dimInner, obsidian);
        c.box(x - cladding, y - cladding, z - cladding, dimInner, dimInner, 1, obsidian);
        c.box(x + cladding, y - cladding, z - cladding, 1, dimInner, dimInner, obsidian);
        c.box(x - cladding, y + cladding, z - cladding, dimInner, 1, dimInner, obsidian);
        c.box(x - cladding, y - cladding, z + cladding, dimInner, dimInner, 1, obsidian);
        c.box(x - core, y - core, z - core, dimCore, dimCore, dimCore, hbm("ancient_scrap").defaultBlockState());

        // Access passage
        c.concreteBox(x + 6, y - 2, z - 1, 2, 1, 3);
        c.box(x + 4, y - 1, z - 1, 5, 3, 3, radon);
        c.concreteBox(x + 6, y + 2, z - 1, 2, 1, 3);
    }
}
