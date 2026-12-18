package com.hbm.port.worldgen.ntm;

import net.minecraft.core.BlockPos;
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
    public NtmTemplatePiece(StructureTemplateManager manager, ResourceLocation template, BlockPos pos,
                            Rotation rotation) {
        super(NtmStructures.TEMPLATE_PIECE.get(), 0, manager, template, template.toString(), settings(rotation), pos);
    }

    public NtmTemplatePiece(StructureTemplateManager manager, CompoundTag tag) {
        super(NtmStructures.TEMPLATE_PIECE.get(), tag, manager,
                id -> settings(Rotation.valueOf(tag.getString("Rot"))));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true).addProcessor(NtmVariants.INSTANCE);
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext context,
                                         CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", this.placeSettings.getRotation().name());
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random,
                                    BoundingBox box) {
        // The original templates carry no data markers.
    }
}
