package com.hbm.port.explosion;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockProcessorNoDamage}: no drops and no removal, only the optional mutator pre on solids
 * and post on air. The original cleared the affected set afterwards to suppress block-damage
 * particles; the port's SFX does not read the set, so clearing would only lose test information.
 */
public class BlockProcessorNoDamage implements IBlockProcessor {
    protected IBlockMutator convert;

    public BlockProcessorNoDamage() { }

    public BlockProcessorNoDamage withBlockEffect(IBlockMutator convert) {
        this.convert = convert;
        return this;
    }

    @Override
    public void process(ExplosionVNT explosion, Level level, double x, double y, double z, Set<BlockPos> affectedBlocks) {
        List<BlockPos> positions = new ArrayList<>(affectedBlocks);
        if (convert == null) return;
        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) convert.mutatePre(explosion, state, pos);
        }
        for (BlockPos pos : positions) {
            if (level.getBlockState(pos).isAir()) convert.mutatePost(explosion, pos);
        }
    }
}
