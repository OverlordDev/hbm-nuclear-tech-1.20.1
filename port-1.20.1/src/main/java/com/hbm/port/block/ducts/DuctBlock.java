package com.hbm.port.block.ducts;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.IFluidConnector;
import com.hbm.port.block.fluidvalves.ExhaustPipeAnchorEntity;
import com.hbm.port.block.fluidvalves.FluidValves;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

abstract class DuctBlock extends BaseEntityBlock {
    final boolean exhaust;

    DuctBlock(boolean box, boolean exhaust) {
        super((box ? Properties.of().noOcclusion().dynamicShape().sound(DuctsRegistration.PIPE) : Properties.of().sound(SoundType.STONE))
                .strength(5, 10).requiresCorrectToolForDrops());
        this.exhaust = exhaust;
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public DuctEntity newBlockEntity(BlockPos pos, BlockState state) { return DuctEntity.create(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, DuctsRegistration.ENTITY.get(), DuctEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return !exhaust && FluidValves.handleIdentifier(level, pos, player, player.getItemInHand(hand))
                ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID)
    public static final class Identifier {
        // Vanilla normally skips Block.use while sneaking with a nonempty hand.
        @SubscribeEvent public static void allowSneaking(PlayerInteractEvent.RightClickBlock event) {
            if (event.getItemStack().getItem() instanceof ItemFluidIdentifier && event.getEntity().isShiftKeyDown()
                    && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DuctBlock duct && !duct.exhaust) {
                event.setUseBlock(Event.Result.ALLOW);
            }
        }
    }

    static class Box extends DuctBlock {
        static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 14);
        Box() { this(false); }
        Box(boolean exhaust) { super(true, exhaust); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(VARIANT); }
        int meta(BlockState state) { return state.getValue(VARIANT); }

        @Override public ItemStack getCloneItemStack(BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
            return DuctsRegistration.stack(this, meta(state), 1);
        }

        EnumSet<Direction> connections(BlockGetter level, BlockPos pos) {
            EnumSet<Direction> sides = EnumSet.noneOf(Direction.class);
            if (!(level.getBlockEntity(pos) instanceof DuctEntity duct)) return sides;
            for (Direction side : Direction.values()) {
                var other = level.getBlockEntity(pos.relative(side));
                Direction face = side.getOpposite();
                if (other instanceof IFluidConnector connector) {
                    if (exhaust) {
                        for (var smoke : DuctEntity.SMOKES) if (connector.canConnect(smoke, face)) sides.add(side);
                    } else if (connector.canConnect(duct.getFluidType(), face)) sides.add(side);
                } else if (other instanceof ExhaustPipeAnchorEntity anchor && anchor.canConnect(exhaust ? DuctEntity.SMOKES[0] : duct.getFluidType(), face)) {
                    sides.add(side);
                }
            }
            if (sides.size() == 1) sides.add(sides.iterator().next().getOpposite());
            return sides;
        }

        @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            var sides = connections(level, pos);
            int low = 2 + meta(state) / 3, high = 16 - low;
            int core = sides.size() == 2 ? low : low - 1;
            VoxelShape shape = box(core, core, core, 16 - core, 16 - core, 16 - core);
            for (Direction d : sides) {
                shape = Shapes.or(shape, box(d == Direction.WEST ? 0 : low, d == Direction.DOWN ? 0 : low, d == Direction.NORTH ? 0 : low,
                        d == Direction.EAST ? 16 : high, d == Direction.UP ? 16 : high, d == Direction.SOUTH ? 16 : high));
            }
            return shape;
        }

        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.create(getCollisionShape(state, level, pos, context).bounds());
        }
    }

    static final class Exhaust extends Box {
        static final IntegerProperty SIZE = IntegerProperty.create("variant", 0, 4);
        Exhaust() { super(true); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SIZE); }
        @Override int meta(BlockState state) { return state.getValue(SIZE) * 3; }
    }

    static final class Gauge extends DuctBlock {
        static final DirectionProperty FACE = BlockStateProperties.FACING;
        Gauge() { super(false, false); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE); }
        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACE, context.getNearestLookingDirection().getOpposite());
        }
        @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACE, rotation.rotate(state.getValue(FACE))); }
        @Override public BlockState mirror(BlockState state, Mirror mirror) { return rotate(state, mirror.getRotation(state.getValue(FACE))); }
    }

    static final class Paint extends DuctBlock implements ISpecialToolable {
        static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");
        Paint(boolean exhaust) {
            super(false, exhaust);
            registerDefaultState(defaultBlockState().setValue(HIDDEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(HIDDEN); }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof BlockItem item && level.getBlockEntity(pos) instanceof DuctEntity duct && duct.paint == null) {
                BlockState paint = item.getBlock().defaultBlockState();
                if (stack.getTagElement("BlockStateTag") != null) {
                    CompoundTag nbt = NbtUtils.writeBlockState(paint);
                    nbt.put("Properties", stack.getTagElement("BlockStateTag"));
                    paint = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), nbt);
                }
                if (duct.allowed(paint)) {
                    if (!level.isClientSide) duct.setPaint(paint);
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
            }
            return super.use(state, level, pos, player, hand, hit);
        }

        @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
            if (tool == SpecialToolType.DEFUSER) {
                if (!level.isClientSide) level.setBlockAndUpdate(pos, level.getBlockState(pos).cycle(HIDDEN));
                return true;
            }
            if (tool != SpecialToolType.SCREWDRIVER || !(level.getBlockEntity(pos) instanceof DuctEntity duct) || duct.paint == null) return false;
            if (!level.isClientSide) duct.setPaint(null);
            return true;
        }
    }
}
