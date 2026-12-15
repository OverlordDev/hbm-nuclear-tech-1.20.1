package com.hbm.port.block.final1;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code BlockMultiSlab}: one slab block carrying a {@code variant} metadata property
 * per base material, delegating hardness and explosion resistance to that base block exactly
 * as the original {@code getBlockHardness}/{@code getExplosionResistance} overrides do. The
 * separate double block mirrors the original second {@code BlockMultiSlab} whose drop is two
 * single slabs and whose placement merge replaces the single slab. Variant items carry the
 * variant in the {@code BlockStateTag} written by the {@code copy_state} loot function, the
 * same encoding the jungle variant bricks use.
 */
final class MultiSlab extends SlabBlock {
    /**
     * Shared static property (the {@code VariantBrick} pattern): {@code createBlockStateDefinition}
     * runs inside the {@code SlabBlock} constructor, before any instance field is set. The range
     * covers the largest family (7); placement clamps to each family's own base count.
     */
    static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 6);
    private final String family;
    private final String[] bases;
    private final Supplier<Block> pair;

    MultiSlab(Properties properties, String family, String[] bases, Supplier<Block> pair) {
        super(properties);
        this.family = family;
        this.bases = bases;
        this.pair = pair;
        registerDefaultState(defaultBlockState().setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    static ItemStack stack(Block block, int variant) {
        ItemStack stack = new ItemStack(block);
        if (variant != 0) stack.getOrCreateTagElement("BlockStateTag").putString("variant", Integer.toString(variant));
        return stack;
    }

    static int variantOf(ItemStack stack, int max) {
        CompoundTag tag = stack.getTagElement("BlockStateTag");
        if (tag == null) return 0;
        try {
            return Math.max(0, Math.min(max, Integer.parseInt(tag.getString("variant"))));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    int variantOf(ItemStack stack) {
        return variantOf(stack, bases.length - 1);
    }

    Block baseBlock(int variant) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", bases[Math.min(variant, bases.length - 1)]));
    }

    String[] bases() {
        return bases;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        int v = variantOf(context.getItemInHand());
        if (state.getValue(TYPE) == SlabType.DOUBLE) {
            Block pairBlock = pair.get();
            return pairBlock.defaultBlockState().setValue(MultiDoubleSlab.VARIANT, v);
        }
        return state.setValue(VARIANT, v).setValue(WATERLOGGED, false);
    }

    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return baseBlock(state.getValue(VARIANT)).getExplosionResistance();
    }

    /**
     * The 1.20.1 {@code destroySpeed} is a fixed per-block field, so the original per-variant
     * {@code getBlockHardness} delegation is reproduced in the mining progress instead: the
     * vanilla formula with the base block's hardness. {@code getDestroySpeed} on the state
     * still reports the variant-0 properties value.
     */
    @Override
    public float getDestroyProgress(BlockState state, net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos) {
        float hardness = baseBlock(state.getValue(VARIANT)).defaultBlockState().getDestroySpeed(level, pos);
        if (hardness < 0.0F) return 0.0F;
        int i = state.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(state) ? 30 : 1;
        return player.getDigSpeed(state, pos) / hardness / (float) i;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        // BlockMultiSlab.onPlayerStep delegates to a BlockSpeedy base (asphalt here).
        if (bases[Math.min(state.getValue(VARIANT), bases.length - 1)].equals("asphalt")) {
            Block base = baseBlock(state.getValue(VARIANT));
            base.stepOn(level, pos, base.defaultBlockState(), entity);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("block.hbm." + family + ".variant." + bases[variantOf(stack)]));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return stack(this, state.getValue(VARIANT));
    }
}

final class MultiDoubleSlab extends Block {
    static final IntegerProperty VARIANT = MultiSlab.VARIANT;
    private final String family;
    private final String[] bases;
    private final Supplier<Block> single;

    MultiDoubleSlab(Properties properties, String family, String[] bases, Supplier<Block> single) {
        super(properties);
        this.family = family;
        this.bases = bases;
        this.single = single;
        registerDefaultState(defaultBlockState().setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    private Block baseBlock(int variant) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", bases[Math.min(variant, bases.length - 1)]));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(VARIANT, MultiSlab.variantOf(context.getItemInHand(), bases.length - 1));
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return baseBlock(state.getValue(VARIANT)).getExplosionResistance();
    }

    @Override
    public float getDestroyProgress(BlockState state, net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos) {
        float hardness = baseBlock(state.getValue(VARIANT)).defaultBlockState().getDestroySpeed(level, pos);
        if (hardness < 0.0F) return 0.0F;
        int i = state.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(state) ? 30 : 1;
        return player.getDigSpeed(state, pos) / hardness / (float) i;
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("block.hbm." + family + ".variant." + bases[MultiSlab.variantOf(stack, bases.length - 1)]));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return MultiSlab.stack(single.get(), state.getValue(VARIANT));
    }
}
