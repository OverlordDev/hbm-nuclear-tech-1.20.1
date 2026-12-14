package com.hbm.port.block.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

// Gas blocks belong to the gas slice. Resolve at emission time so it can load independently.
final class Outgas {
    static final ResourceLocation RADON = new ResourceLocation(HbmPort.MOD_ID, "gas_radon");
    static final ResourceLocation DENSE = new ResourceLocation(HbmPort.MOD_ID, "gas_radon_dense");

    private Outgas() { }

    static void emit(Level level, BlockPos pos, ResourceLocation id) {
        if (!level.getBlockState(pos).is(Blocks.AIR)) return;
        Block gas = ForgeRegistries.BLOCKS.getValue(id);
        if (gas != null && gas != Blocks.AIR) level.setBlockAndUpdate(pos, gas.defaultBlockState());
    }
}

final class CoriumCobble extends Block {
    CoriumCobble(Properties properties) { super(properties); }

    // BlockOutgas rate 1 was only a tickRate override. It never scheduled a repeating tick.
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Outgas.emit(level, pos.relative(Direction.getRandom(random)), Outgas.RADON);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moved) {
        if (!level.isClientSide && level.random.nextInt(3) == 0) {
            for (Direction dir : Direction.values()) Outgas.emit(level, pos.relative(dir), Outgas.RADON);
        }
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) {
            Outgas.emit(level, pos, Outgas.RADON);
        }
    }
}

final class NuclearWasteBlock extends HazardBlock {
    NuclearWasteBlock(Properties properties) { super(properties); }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).is(this)) return;
        Direction dir = Direction.getRandom(random);
        if (random.nextInt(2) == 0) Outgas.emit(level, pos.relative(dir), Outgas.DENSE);
        super.tick(state, level, pos, random);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (Direction dir : Direction.values()) {
            if (!level.isEmptyBlock(pos.relative(dir))) continue;
            double x = pos.getX() + 0.5 + random.nextDouble() * 3 - 1.5;
            double y = pos.getY() + 0.5 + random.nextDouble() * 3 - 1.5;
            double z = pos.getZ() + 0.5 + random.nextDouble() * 3 - 1.5;
            double distance = 0.5 + random.nextDouble();
            if (dir.getStepX() != 0) x = pos.getX() + 0.5 + dir.getStepX() * distance;
            if (dir.getStepY() != 0) y = pos.getY() + 0.5 + dir.getStepY() * distance;
            if (dir.getStepZ() != 0) z = pos.getZ() + 0.5 + dir.getStepZ() * distance;
            level.addParticle(ParticleTypes.MYCELIUM, x, y, z, 0, 0, 0);
        }
    }
}
