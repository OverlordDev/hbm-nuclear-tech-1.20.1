package com.hbm.port.block.ladders;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

final class BlockOutgas extends Block {
    private static final ResourceLocation ASBESTOS = new ResourceLocation(HbmPort.MOD_ID, "gas_asbestos");

    BlockOutgas(boolean broken) {
        super(properties(broken));
    }

    private static Properties properties(boolean broken) {
        Properties properties = Properties.of().strength(1, 20).sound(SoundType.GLASS).requiresCorrectToolForDrops();
        return broken ? properties.randomTicks() : properties;
    }

    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return player.hasCorrectToolForDrops(state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? state : Blocks.STONE.defaultBlockState());
    }

    private static void emit(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.AIR)) return;
        Block gas = ForgeRegistries.BLOCKS.getValue(ASBESTOS);
        if (gas != null && gas != Blocks.AIR) level.setBlockAndUpdate(pos, gas.defaultBlockState());
    }

    // The original tickRate of 5 did not schedule a repeating tick.
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        emit(level, pos.relative(Direction.getRandom(random)));
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!state.isRandomlyTicking() || !level.getBlockState(pos.above()).is(Blocks.AIR)) return;
        if (!level.isClientSide && level.random.nextInt(10) == 0) emit(level, pos.above());
        if (level.isClientSide) {
            for (int i = 0; i < 5; i++) {
                level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + level.random.nextFloat(), pos.getY() + 1.1,
                        pos.getZ() + level.random.nextFloat(), 0, 0, 0);
            }
        }
    }

    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) emit(level, pos);
    }
}
