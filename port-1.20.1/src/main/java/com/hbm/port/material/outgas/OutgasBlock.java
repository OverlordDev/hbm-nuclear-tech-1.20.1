package com.hbm.port.material.outgas;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.blocks.generic.BlockOutgas} for the ores and blocks that ship as plain
 * blocks: the uranium ores (radon), the asbestos ore and block (asbestos gas) and, through
 * {@code NetherCoalBlock}, the nether coal ore (carbon monoxide).
 *
 * <p>Original behaviour: with {@code randomTick} the block ticks randomly and every tick turns one
 * random neighbouring air block into its gas; with {@code onBreak} the broken block is replaced by
 * the gas. Asbestos gas additionally puffs out of the top face when something walks on the block
 * ({@code onEntityWalking}: 1 in 10 a gas block above plus five town-aura particles). The gas
 * blocks are resolved by id at emission time so the gas slice stays independent.</p>
 */
public class OutgasBlock extends Block {
    public static final ResourceLocation RADON = new ResourceLocation(HbmPort.MOD_ID, "gas_radon");
    public static final ResourceLocation MONOXIDE = new ResourceLocation(HbmPort.MOD_ID, "gas_monoxide");
    public static final ResourceLocation ASBESTOS = new ResourceLocation(HbmPort.MOD_ID, "gas_asbestos");

    private final ResourceLocation gas;
    private final boolean randomTick;
    private final boolean onBreak;

    public OutgasBlock(Properties properties, ResourceLocation gas, boolean randomTick, boolean onBreak) {
        super(randomTick ? properties.randomTicks() : properties);
        this.gas = gas;
        this.randomTick = randomTick;
        this.onBreak = onBreak;
    }

    /** Convenience for the common {@code BlockOutgas(Material, true, 5, true)} constructor call. */
    public static OutgasBlock radon(Properties properties) {
        return new OutgasBlock(properties, RADON, true, true);
    }

    public static OutgasBlock asbestos(Properties properties) {
        return new OutgasBlock(properties, ASBESTOS, true, true);
    }

    public ResourceLocation gas() {
        return gas;
    }

    /** Turns {@code pos} into this block's gas when it is air; returns whether it did. */
    public static boolean emit(Level level, BlockPos pos, ResourceLocation gasId) {
        if (!level.getBlockState(pos).isAir()) return false;
        Block gas = ForgeRegistries.BLOCKS.getValue(gasId);
        if (gas == null || gas == net.minecraft.world.level.block.Blocks.AIR) return false;
        level.setBlockAndUpdate(pos, gas.defaultBlockState());
        return true;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        emit(level, pos.relative(Direction.getRandom(random)), gas);
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        if (onBreak) emit(level, pos, gas);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!(level instanceof ServerLevel server) || !randomTick || !ASBESTOS.equals(gas)) return;
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir()) return;
        if (level.random.nextInt(10) == 0) emit(level, above, gas);
        server.sendParticles(ParticleTypes.MYCELIUM, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                5, 0.4, 0.0, 0.4, 0.0);
    }
}
