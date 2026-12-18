package com.hbm.port.block.machines3;

import com.hbm.port.machine.autosawicf.AutosawEntity;
import com.hbm.port.machine.foundry.ItemMold;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

final class MachineBlock extends BaseEntityBlock implements ISpecialToolable {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty SNACKS = BooleanProperty.create("snacks");
    static final BooleanProperty PART = BooleanProperty.create("part");

    MachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, false).setValue(SNACKS, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, SNACKS);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) || state.is(Machines3Registration.VENDING.get())) return null;
        if (level.isClientSide) return createTickerHelper(type, Machines3Registration.ENTITY.get(), (world, pos, block, entity) -> entity.animate());
        return createTickerHelper(type, Machines3Registration.ENTITY.get(), (world, pos, block, entity) -> entity.tick());
    }

    static List<BlockPos> cells(BlockState state, BlockPos core) {
        List<BlockPos> cells = new ArrayList<>();
        Direction front = state.getValue(FACING);
        if (state.is(Machines3Registration.MILL.get())) {
            BlockPos.betweenClosed(core.offset(-2, 0, -2), core.offset(2, 2, 2)).forEach(p -> cells.add(p.immutable()));
        } else if (state.is(Machines3Registration.CASTER.get()) || state.is(Machines3Registration.INTAKE.get())) {
            boolean caster = state.is(Machines3Registration.CASTER.get());
            for (int z = 0; z <= (caster ? 6 : 1); z++) for (int x = 0; x <= 1; x++) {
                BlockPos base = core.relative(front, -z).relative(front.getClockWise(), x);
                cells.add(base);
                if (caster && z < 2) {
                    cells.add(base.above());
                    cells.add(base.above(2));
                }
            }
        } else {
            cells.add(core);
            if (state.is(Machines3Registration.VENDING.get())) cells.add(core.above());
        }
        return cells;
    }

    private static BlockPos center(BlockState state, BlockPos origin) {
        return state.is(Machines3Registration.MILL.get()) ? origin.relative(state.getValue(FACING), -2) : origin;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction dir = context.getHorizontalDirection();
        BlockState state = defaultBlockState().setValue(FACING, this == Machines3Registration.THRESHER.get() ? dir : dir.getOpposite());
        Level level = context.getLevel();
        for (BlockPos p : cells(state, center(state, context.getClickedPos()))) {
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced()) return null;
        }
        return state.setValue(PART, this == Machines3Registration.MILL.get());
    }

    /** Builds the whole machine around its core, for the structure templates that place only the core. */
    public void buildAt(LevelAccessor level, BlockPos core, Direction facing) {
        BlockState at = level.getBlockState(core);
        BlockState state = defaultBlockState().setValue(FACING, facing)
                .setValue(SNACKS, at.is(this) && at.getValue(SNACKS));
        for (BlockPos p : cells(state, core)) {
            level.setBlock(p, state.setValue(PART, !core.equals(p)), Block.UPDATE_ALL);
            if (level.getBlockEntity(p) instanceof MachineEntity entity) {
                entity.core = core;
                entity.setChanged();
            }
        }
    }

    @Override public void setPlacedBy(Level level, BlockPos origin, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = center(state, origin);
        for (BlockPos p : cells(state, core)) {
            level.setBlock(p, state.setValue(PART, !core.equals(p)), Block.UPDATE_ALL);
            if (level.getBlockEntity(p) instanceof MachineEntity entity) {
                entity.core = core;
                entity.setChanged();
            }
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (state.is(next.getBlock())) return;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineEntity part && !part.removing) {
            MachineEntity root = part.root();
            if (root != null) {
                root.removing = true;
                Containers.dropContents(level, root.core, root.inventory);
                popResource(level, root.core, root.scraps(root.amount));
                for (BlockPos p : cells(state, root.core)) {
                    if (p.equals(pos) || !(level.getBlockEntity(p) instanceof MachineEntity other) || !other.core.equals(root.core)) continue;
                    other.removing = true;
                    level.removeBlock(p, false);
                }
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineEntity part)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResult.SUCCESS;
        MachineEntity root = part.root();
        if (root == null) return InteractionResult.PASS;
        if (state.is(Machines3Registration.VENDING.get())) {
            if (!held.is(Machines3Registration.item("coin_token"))) return InteractionResult.PASS;
            ItemStack offer = VendingOffers.roll(state.getValue(SNACKS), level.random);
            if (offer.isEmpty()) return InteractionResult.PASS;
            held.shrink(1);
            Direction dir = state.getValue(FACING);
            level.addFreshEntity(new ItemEntity(level, pos.getX() + .5 + dir.getStepX() * .75, root.core.getY() + .25,
                    pos.getZ() + .5 + dir.getStepZ() * .75, offer));
            HbmSounds.play(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, "weapon.reload.boltOpen", 1, .75F);
        } else if (state.is(Machines3Registration.THRESHER.get())) {
            if (player.isShiftKeyDown() || !(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;
            var fuel = ItemFluidIdentifier.getPrimary(held);
            if (!AutosawEntity.acceptedFuels.contains(fuel)) return InteractionResult.PASS;
            root.input.setTankType(fuel);
            player.displayClientMessage(Component.literal("Changed type to ").append(Component.translatable(fuel.getUnlocalizedName())).append("!"), false);
        } else if (state.is(Machines3Registration.CASTER.get()) && held.getItem() instanceof ItemMold && root.inventory.getItem(0).isEmpty()) {
            root.inventory.setItem(0, held.split(1));
            HbmSounds.play(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, "item.upgradePlug", 1, 1);
        } else if (state.is(Machines3Registration.CASTER.get()) && held.getItem() instanceof ShovelItem) {
            if (root.amount > 0) player.getInventory().placeItemBackInInventory(root.scraps(root.amount));
        } else if (root.inventory.getContainerSize() > 0 && player instanceof ServerPlayer server && !player.isShiftKeyDown()) {
            NetworkHooks.openScreen(server, new SimpleMenuProvider((id, inv, p) -> new MachineMenu(id, inv, root), getName()), root.core);
        } else return InteractionResult.PASS;
        root.setChanged();
        return InteractionResult.CONSUME;
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER || !(level.getBlockEntity(pos) instanceof MachineEntity part)) return false;
        if (this != Machines3Registration.CASTER.get() && this != Machines3Registration.THRESHER.get()) return false;
        if (level.isClientSide) return true;
        MachineEntity root = part.root();
        if (root == null) return false;
        if (this == Machines3Registration.THRESHER.get()) root.suspended = !root.suspended;
        else if (!root.inventory.getItem(0).isEmpty()) player.getInventory().placeItemBackInInventory(root.inventory.removeItemNoUpdate(0));
        else return false;
        root.setChanged();
        return true;
    }
}
