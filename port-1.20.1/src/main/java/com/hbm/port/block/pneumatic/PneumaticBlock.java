package com.hbm.port.block.pneumatic;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidConnector;
import com.hbm.port.block.fluidvalves.PneumoPipeAnchorEntity;
import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

class PneumaticBlock extends Block implements EntityBlock {
    final Kind kind;

    PneumaticBlock(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    static final class Access extends PneumaticBlock {
        Access(Properties props) { super(props, Kind.ACCESS); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(BlockStateProperties.FACING, context.getNearestLookingDirection().getOpposite());
        }
    }

    static final class Tube extends PneumaticBlock {
        Tube(Properties props) { super(props.dynamicShape(), Kind.TUBE); }

        static boolean connects(BlockGetter level, BlockPos pos, Direction dir, PneumaticEntity tube) {
            BlockEntity other = level.getBlockEntity(pos.relative(dir));
            return other instanceof PneumaticEntity || other instanceof PneumoPipeAnchorEntity a && a.canConnectPneumatic(dir.getOpposite())
                    || tube != null && tube.canConnect(HbmFluids.AIR, dir) && other instanceof IFluidConnector c && c.canConnect(HbmFluids.AIR, dir.getOpposite());
        }

        private VoxelShape shape(BlockGetter level, BlockPos pos, boolean outline) {
            VoxelShape result = box(5, 5, 5, 11, 11, 11);
            if (level.getBlockEntity(pos) instanceof PneumaticEntity tube) {
                for (Direction dir : Direction.values()) {
                    if (!connects(level, pos, dir, tube) && !(outline && (dir == tube.input || dir == tube.output))) continue;
                    int x = dir.getStepX(), y = dir.getStepY(), z = dir.getStepZ();
                    result = Shapes.or(result, box(x < 0 ? 0 : 5, y < 0 ? 0 : 5, z < 0 ? 0 : 5,
                            x > 0 ? 16 : 11, y > 0 ? 16 : 11, z > 0 ? 16 : 11));
                }
            }
            return outline ? Shapes.create(result.bounds()) : result;
        }

        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape(level, pos, true);
        }
        @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape(level, pos, false);
        }
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return kind.tube() ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PneumaticEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || kind == Kind.ACCESS ? null : (world, pos, s, entity) -> ((PneumaticEntity) entity).tick();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PneumaticEntity be)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        SpecialToolType tool = SpecialToolType.getType(held);
        if (kind.tube() && tool == SpecialToolType.SCREWDRIVER) {
            if (!level.isClientSide) be.rotatePort(player.isShiftKeyDown());
        } else if (kind == Kind.PAINT && tool == SpecialToolType.HAND_DRILL) {
            be.paint = null;
        } else if (kind == Kind.PAINT && tool == SpecialToolType.DEFUSER) {
            be.hidden = !be.hidden;
        } else if (kind == Kind.PAINT && be.paint == null && held.getItem() instanceof BlockItem item && item.getBlock() != this
                && item.getBlock() != Blocks.GRASS_BLOCK && item.getBlock().defaultBlockState().isSolidRender(level, pos)) {
            be.paint = item.getBlock().defaultBlockState();
        } else {
            if (player.isShiftKeyDown() || kind.tube() && be.input == null && be.output == null) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) NetworkHooks.openScreen(server, be, buf -> buf.writeEnum(kind));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, UPDATE_ALL);
            level.updateNeighborsAt(pos, this);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (kind.storage() && level.getBlockEntity(pos) instanceof PneumaticEntity be) be.unpack(stack);
    }

    @Override public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean harvest, FluidState fluid) {
        if (kind == Kind.CLUTTER && !level.isClientSide && level.getBlockEntity(pos) instanceof PneumaticEntity be) {
            be.keep = PneumaticRegistration.keepContents;
            if (!be.keep && !harvest && !player.isCreative()) popResource(level, pos, new ItemStack(this));
            if (be.keep && harvest && !player.isCreative()) {
                ItemStack packed = be.pack();
                if (packed.hasTag()) {
                    try {
                        var stream = new ByteArrayOutputStream();
                        NbtIo.writeCompressed(packed.getTag(), stream);
                        be.keep = stream.size() <= 6000;
                    } catch (IOException ex) {
                        be.keep = false;
                    }
                    if (!be.keep) player.displayClientMessage(Component.literal("Warning: Container NBT exceeds 6kB, contents will be ejected!"), false);
                }
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (kind.storage() && !(params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof Player)) return List.of();
        List<ItemStack> drops = super.getDrops(state, params);
        if (kind.storage() && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PneumaticEntity be
                && (kind == Kind.MONO || be.keep)) drops.replaceAll(s -> s.is(asItem()) ? be.pack() : s);
        return drops;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof PneumaticEntity be) {
            if (kind == Kind.IMPORTER || kind == Kind.EXPORTER || kind == Kind.CLUTTER && !be.keep) {
                for (int i = kind == Kind.EXPORTER ? 9 : 0; i < kind.slots; i++) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), be.items.getItem(i));
                }
                level.updateNeighbourForOutputSignal(pos, this);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
