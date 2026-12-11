package com.hbm.port.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of com.hbm.blocks.generic.BlockNoSpawn: no mob may spawn on this block. The 1.20.1
 * equivalent of the old canCreatureSpawn override is the block's isValidSpawn predicate;
 * the Forge spawn-placement hook is overridden as well so both paths agree.
 */
public class NoSpawnBlock extends Block {
    public NoSpawnBlock(Properties properties) {
        super(properties.isValidSpawn((state, level, pos, entityType) -> false));
    }

    @Override
    public boolean isValidSpawn(BlockState state, BlockGetter level, BlockPos pos, SpawnPlacements.Type type, EntityType<?> entityType) {
        return false;
    }
}
