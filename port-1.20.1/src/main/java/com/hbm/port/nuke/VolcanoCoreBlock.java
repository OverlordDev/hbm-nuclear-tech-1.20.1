package com.hbm.port.nuke;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Port of the block half of {@code com.hbm.blocks.bomb.BlockVolcano}: the unbreakable volcano core
 * the tectonic missile places at its impact point. The original block entity grew the volcano,
 * blasted magma channels, melted the surface and spewed tagged shrapnel; that tile entity depends
 * on {@code ExplosionNT}, {@code EntityShrapnel}, the custom volcanic fluid and the particle
 * network, none of which are part of this slice, so the port keeps the original block properties
 * (unbreakable, resistance 10,000) and the texture and documents the static core as a deviation.
 */
public class VolcanoCoreBlock extends Block {
    public VolcanoCoreBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(-1.0F, 10_000F)
                .sound(SoundType.STONE)
                .noLootTable());
    }
}
