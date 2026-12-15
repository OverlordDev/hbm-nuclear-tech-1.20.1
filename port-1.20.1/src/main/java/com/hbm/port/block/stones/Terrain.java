package com.hbm.port.block.stones;

import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.machine.rbmk.RbmkDebrisBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BiomeStone extends Rock {
    static final BooleanProperty COVERED = BooleanProperty.create("covered");
    BiomeStone() {
        super(5, 10);
        registerDefaultState(defaultBlockState().setValue(COVERED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(COVERED); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(COVERED, context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    @Override public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        return dir == Direction.UP ? state.setValue(COVERED, neighbor.is(this)) : state;
    }
}

final class ResourceStone extends Rock {
    private final String suffix;
    ResourceStone(String suffix) {
        super(5, 10);
        this.suffix = suffix;
    }

    @Override public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
        super.spawnAfterBreak(state, level, pos, tool, xp);
        if (suffix.equals("_asbestos") && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0
                && level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, GasesRegistration.GAS_ASBESTOS.get().defaultBlockState());
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (suffix.equals("_malachite")) {
            ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
            int fortune = tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
            for (ItemStack stack : drops) if (fortune > 0 && stack.is(StonesRegistration.item("chunk_malachite"))) {
                stack.setCount(3 + fortune + params.getLevel().random.nextInt(fortune + 2));
            }
        }
        return drops;
    }
}

final class Formation extends Rock {
    private final Direction support;
    Formation(boolean hanging) {
        super(Properties.of().strength(0.5F, 2).noCollission());
        support = hanging ? Direction.UP : Direction.DOWN;
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos anchor = pos.relative(support);
        return level.getBlockState(anchor).isFaceSturdy(level, anchor, support.getOpposite());
    }

    @Override public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }
}

final class BoronLayer extends Block {
    static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
    private static final VoxelShape[] SHAPES = new VoxelShape[9];
    static {
        SHAPES[0] = Shapes.empty();
        for (int i = 1; i <= 8; i++) SHAPES[i] = box(0, 0, 0, 16, 2 * i, 16);
    }

    BoronLayer() { super(Properties.of().strength(0.1F, 0).sound(SoundType.SAND).noOcclusion()); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(LAYERS); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(LAYERS)];
    }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(LAYERS) - 1];
    }
    @Override public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) { return 0; }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos base = pos.below();
        BlockState below = level.getBlockState(base);
        if (below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE)) return false;
        if (below.is(this)) return below.getValue(LAYERS) == 8;
        return below.is(BlockTags.LEAVES) || below.is(StonesRegistration.block("zirnox_destroyed"))
                || below.getBlock() instanceof RbmkDebrisBlock || below.isSolidRender(level, base);
    }

    @Override public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }
}
