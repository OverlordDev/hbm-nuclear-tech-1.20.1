package com.hbm.port.explosion;

import com.hbm.port.block.bomb.ExplosiveBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockProcessorStandard}: drops at {@code 1 / size} (or the mutators), then the block is
 * exploded away, then the optional mutator runs pre on solids and post on the resulting air. The
 * 1.7.10 {@code onBlockExploded} air-setting becomes a plain removal unless a mutator already
 * replaced the block; ported {@link ExplosiveBlock}s detonate through {@code onBlownUp} instead,
 * like the {@code BombExplosion} helper.
 */
public class BlockProcessorStandard implements IBlockProcessor {
    protected IDropChanceMutator chance;
    protected IFortuneMutator fortune;
    protected IBlockMutator convert;

    public BlockProcessorStandard() { }

    public BlockProcessorStandard withChance(IDropChanceMutator chance) {
        this.chance = chance;
        return this;
    }

    public BlockProcessorStandard withFortune(IFortuneMutator fortune) {
        this.fortune = fortune;
        return this;
    }

    public BlockProcessorStandard withBlockEffect(IBlockMutator convert) {
        this.convert = convert;
        return this;
    }

    @Override
    public void process(ExplosionVNT explosion, Level level, double x, double y, double z, Set<BlockPos> affectedBlocks) {
        List<BlockPos> positions = new ArrayList<>(affectedBlocks);
        float dropChance = 1.0F / explosion.size;

        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            Block block = state.getBlock();
            if (block instanceof ExplosiveBlock explosive) {
                explosive.onBlownUp(level, pos, state);
                continue;
            }
            if (chance != null) dropChance = chance.mutateDropChance(explosion, state, pos, dropChance);
            int dropFortune = fortune == null ? 0 : fortune.mutateFortune(explosion, state, pos);
            if (level.random.nextFloat() < dropChance) {
                Block.dropResources(state, level, pos, level.getBlockEntity(pos), explosion.exploder, tool(dropFortune));
            }
            if (convert != null) convert.mutatePre(explosion, state, pos);
            if (level.getBlockState(pos) == state) level.removeBlock(pos, false);
        }

        if (convert != null) {
            for (BlockPos pos : positions) {
                if (level.getBlockState(pos).isAir()) convert.mutatePost(explosion, pos);
            }
        }
    }

    public BlockProcessorStandard setNoDrop() {
        this.chance = new DropChanceMutatorStandard(0F);
        return this;
    }

    public BlockProcessorStandard setAllDrop() {
        this.chance = new DropChanceMutatorStandard(1F);
        return this;
    }

    public BlockProcessorStandard setFortune(int fortune) {
        this.fortune = (explosion, state, pos) -> fortune;
        return this;
    }

    private static ItemStack tool(int fortune) {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
        if (fortune > 0) stack.enchant(Enchantments.BLOCK_FORTUNE, fortune);
        return stack;
    }
}
