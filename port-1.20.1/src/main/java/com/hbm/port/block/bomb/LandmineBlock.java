package com.hbm.port.block.bomb;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.Landmine}: five blocks sharing one block entity.
 *
 * <p>Original values: hardness 1, resistance 5, {@code Material.iron}, a custom collision/outline
 * box per type, no item drop, support required below (solid top face or a fence), redstone triggers
 * it, losing the support triggers it, and breaking it with a defuser dismantles it into its item.
 * The 1.7.10 {@code safeMode} static is replaced by removing the block directly inside
 * {@link #explode} and the defuser action, so only the player-break path detonates.</p>
 */
public class LandmineBlock extends BaseEntityBlock implements BombBlock, ISpecialToolable {
    private final LandmineKind kind;

    public LandmineBlock(Properties properties, LandmineKind kind) {
        super(properties);
        this.kind = kind;
    }

    public LandmineKind kind() { return this.kind; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.canSurvive(this.defaultBlockState(), context.getLevel(), context.getClickedPos())
                ? this.defaultBlockState() : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState support = level.getBlockState(below);
        return support.isFaceSturdy(level, below, Direction.UP) || support.is(BlockTags.FENCES);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;
        if (level.hasNeighborSignal(pos) || !this.canSurvive(state, level, pos)) this.explode(level, pos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) this.explode(level, pos);
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LandmineBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ExplosivesRegistration.LANDMINE_ENTITY.get(),
                        LandmineBlockEntity::serverTick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.box();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return this.box();
    }

    private VoxelShape box() {
        return Shapes.box(this.kind.minX() / 16D, this.kind.minY() / 16D,
                this.kind.minZ() / 16D, this.kind.maxX() / 16D, this.kind.maxY() / 16D,
                this.kind.maxZ() / 16D);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        level.removeBlock(pos, false);
        this.kind.explode(level, pos);
        return BombReturnCode.DETONATED;
    }

    @Override
    public void explodeEntity(Level level, double x, double y, double z, PrimedExplosiveEntity entity) {
        this.explode(level, BlockPos.containing(x, y, z));
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX,
            float hitY, float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.DEFUSER || level.isClientSide) return false;
        level.removeBlock(pos, false);
        Block.popResource(level, pos, new ItemStack(this));
        return true;
    }
}
