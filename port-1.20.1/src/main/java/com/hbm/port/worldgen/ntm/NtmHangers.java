package com.hbm.port.worldgen.ntm;

import com.hbm.port.block.barbwire.BarbwireRegistration;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Splits a template into the blocks that hang on other blocks (vines, the dungeon chain, the spotlights) and the rest. The vanilla
 * placement runs a shape update after every block, and a hanging block placed before its support is dropped on
 * the spot; the original wrote every block as saved. {@link #SKIP} places everything else, {@link #ONLY} then sets
 * the hangers without any update.
 */
final class NtmHangers extends StructureProcessor {
    static final NtmHangers SKIP = new NtmHangers(false);
    static final NtmHangers ONLY = new NtmHangers(true);
    private static final StructureProcessorType<NtmHangers> TYPE = () -> Codec.unit(SKIP);

    private final boolean only;

    private NtmHangers(boolean only) {
        this.only = only;
    }

    static boolean hanger(BlockState state) {
        if (state.getBlock() instanceof VineBlock || state.is(BarbwireRegistration.DUNGEON_CHAIN.get())) return true;
        var key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return key != null && key.getPath().startsWith("spotlight");
    }

    @Override
    public StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, StructureBlockInfo raw,
                                           StructureBlockInfo info, StructurePlaceSettings settings) {
        // structure_void marks a cell that NtmMultiblocks fills with a machine part: keep whatever stands there.
        if (info.state().is(net.minecraft.world.level.block.Blocks.STRUCTURE_VOID)) return null;
        return hanger(info.state()) == this.only ? info : null;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
