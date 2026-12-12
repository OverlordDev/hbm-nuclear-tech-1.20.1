package com.hbm.port.machine.pwr;

import net.minecraft.world.level.block.Block;

/**
 * The plain PWR structural blocks: casing, fuel, control, channel, heat exchanger, heatsink,
 * neutron source and reflector. The original used {@code BlockGenericTooltip} for six of them and
 * {@code BlockPillarPWR} for the three pillar-textured ones; both are full iron cubes with the
 * same hardness, resistance and no block entity.
 */
public class PwrBlock extends Block {
    public PwrBlock(Properties properties) {
        super(properties);
    }
}
