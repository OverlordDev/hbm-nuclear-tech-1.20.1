package com.hbm.port.block.rad2;

import com.hbm.port.block.radiation.RadiationBlocksRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.bomb.CrystalPulsar} ({@code crystal_pulsar}): Material.iron,
 * hardness 15, resistance infinity. On any neighbor change the original condition ends in
 * {@code || !world.isRemote}, so every server-side neighbor update runs
 * {@code ExplosionChaos.hardenVirus(world, x, y, z, 10)}: it loops xx, yy and zz from -10 to 9
 * inclusive and replaces Dark Crystal with Hardened Dark Crystal when
 * {@code xx*xx + yy*yy + zz*zz < 50} (the original {@code r2 / 2} for r = 10; strict less-than and
 * the asymmetric exclusive upper bound are preserved).</p>
 */
final class CrystalPulsar extends Block {
    static final int RADIUS = 10;

    CrystalPulsar(Properties properties) { super(properties); }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
            boolean moving) {
        if (level.isClientSide) return;
        int radius = RADIUS;
        int limit = radius * radius / 2;
        for (int x = -radius; x < radius; x++) for (int y = -radius; y < radius; y++) {
            for (int z = -radius; z < radius; z++) {
                if (x * x + y * y + z * z >= limit) continue;
                BlockPos target = pos.offset(x, y, z);
                if (level.getBlockState(target).is(Rad2Registration.CRYSTAL_VIRUS.get())) {
                    level.setBlock(target, RadiationBlocksRegistration.CRYSTAL.get().defaultBlockState(), 3);
                }
            }
        }
    }
}
