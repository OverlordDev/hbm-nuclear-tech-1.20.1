package com.hbm.port.material.ore;

import com.hbm.port.material.outgas.OutgasBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The asbestos-only walking and harvest hooks of the original {@code BlockOreBasalt}. */
public final class BasaltAsbestosOreBlock extends Block {
    public BasaltAsbestosOreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        // Silk harvesting bypassed dropBlockAsItemWithChance in 1.7.10.
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) {
            OutgasBlock.emit(level, pos, OutgasBlock.ASBESTOS);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!(level instanceof ServerLevel server) || !level.getBlockState(pos.above()).isAir()) return;
        if (level.random.nextInt(10) == 0) OutgasBlock.emit(level, pos.above(), OutgasBlock.ASBESTOS);
        server.sendParticles(ParticleTypes.MYCELIUM, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D,
                5, 0.4D, 0D, 0.4D, 0D);
    }
}
