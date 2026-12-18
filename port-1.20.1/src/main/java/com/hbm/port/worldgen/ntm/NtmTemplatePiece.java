package com.hbm.port.worldgen.ntm;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A converted 1.7.10 template, placed through the vanilla template machinery. */
public final class NtmTemplatePiece extends TemplateStructurePiece {
    /** Surface height the structure was planned against, and how many blocks deep the foundation may reach. */
    private final int groundY;
    private final int foundation;

    public NtmTemplatePiece(StructureTemplateManager manager, ResourceLocation template, BlockPos pos,
                            Rotation rotation, int groundY, int foundation) {
        super(NtmStructures.TEMPLATE_PIECE.get(), 0, manager, template, template.toString(), settings(rotation), pos);
        this.groundY = groundY;
        this.foundation = foundation;
    }

    public NtmTemplatePiece(StructureTemplateManager manager, CompoundTag tag) {
        super(NtmStructures.TEMPLATE_PIECE.get(), tag, manager,
                id -> settings(Rotation.valueOf(tag.getString("Rot"))));
        this.groundY = tag.getInt("Ground");
        this.foundation = tag.getInt("Foundation");
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true)
                .addProcessor(NtmVariants.INSTANCE);
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext context,
                                         CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", this.placeSettings.getRotation().name());
        tag.putInt("Ground", this.groundY);
        tag.putInt("Foundation", this.foundation);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        if (this.foundation > 0) fillFoundation(level, box);
        this.placeSettings.setBoundingBox(box);
        this.boundingBox = this.template.getBoundingBox(this.placeSettings, this.templatePosition);
        placeTemplate(level, this.template, this.templatePosition, pivot, this.placeSettings, random);
    }

    /**
     * First everything that stands on its own, with the usual shape updates (panes and fences connect), then the
     * vines, chains and spotlights exactly as saved; see {@link NtmHangers}. The original templates carry no data markers.
     */
    static void placeTemplate(net.minecraft.world.level.ServerLevelAccessor level,
                              net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template,
                              BlockPos at, BlockPos pivot, StructurePlaceSettings settings, RandomSource random) {
        template.placeInWorld(level, at, pivot, settings.copy().setKnownShape(false).addProcessor(NtmHangers.SKIP), random, 2);
        template.placeInWorld(level, at, pivot, settings.copy().setKnownShape(true).addProcessor(NtmHangers.ONLY), random, 2 | 16);
        NtmMultiblocks.build(level, template, at, settings);
    }

    private static boolean hollow(BlockState state) {
        return state.isAir() || !state.getFluidState().isEmpty() || state.is(BlockTags.REPLACEABLE);
    }

    /**
     * The 1.7.10 templates were saved without their natural ground, and their floors rest on the terrain of the
     * flat chunks they were built for. On 1.20.1 terrain a floor can hang over a dip, so every column under the
     * footprint whose terrain stops short of the planned ground level is filled up to it with the local ground.
     */
    void fillFoundation(WorldGenLevel level, BoundingBox box) {
        int top = this.groundY - 1;
        int minX = Math.max(box.minX(), this.boundingBox.minX());
        int maxX = Math.min(box.maxX(), this.boundingBox.maxX());
        int minZ = Math.max(box.minZ(), this.boundingBox.minZ());
        int maxZ = Math.min(box.maxZ(), this.boundingBox.maxZ());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!hollow(level.getBlockState(pos.set(x, top, z)))) continue;
                int y = top;
                int floor = Math.max(level.getMinBuildHeight() + 1, top - this.foundation);
                while (y > floor && hollow(level.getBlockState(pos.set(x, y, z)))) y--;
                BlockState support = level.getBlockState(pos.set(x, y, z));
                if (hollow(support)) continue;
                BlockState surface;
                BlockState filler;
                if (support.is(BlockTags.SAND)) {
                    surface = support;
                    filler = support;
                } else if (support.is(Blocks.GRASS_BLOCK) || support.is(Blocks.DIRT) || support.is(Blocks.PODZOL)
                        || support.is(Blocks.MYCELIUM) || support.is(Blocks.COARSE_DIRT) || support.is(Blocks.MUD)
                        || support.is(Blocks.CLAY) || support.is(Blocks.ROOTED_DIRT)) {
                    surface = support.is(Blocks.GRASS_BLOCK) || support.is(Blocks.PODZOL) || support.is(Blocks.MYCELIUM)
                            ? support.getBlock().defaultBlockState() : Blocks.DIRT.defaultBlockState();
                    filler = Blocks.DIRT.defaultBlockState();
                } else {
                    surface = support.getBlock().defaultBlockState();
                    filler = surface;
                }
                for (int fill = y + 1; fill <= top; fill++) {
                    level.setBlock(pos.set(x, fill, z), fill == top ? surface : filler, 2);
                }
            }
        }
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random,
                                    BoundingBox box) {
        // The original templates carry no data markers.
    }
}
