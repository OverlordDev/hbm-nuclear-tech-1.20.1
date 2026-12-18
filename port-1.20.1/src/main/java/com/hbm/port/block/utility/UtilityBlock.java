package com.hbm.port.block.utility;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.radiation.RadiationContamination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import com.hbm.port.api.persist.IPersistentInfoProvider;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.persist.PersistentInfo;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import com.hbm.port.machine.battery.BatteryFormat;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

final class UtilityBlock extends BaseEntityBlock implements ISpecialToolable, IPersistentInfoProvider {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty RUNNING = BlockStateProperties.LIT;
    final String id;
    final int slots;

    UtilityBlock(String id, int slots) {
        super(properties(id));
        this.id = id;
        this.slots = slots;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(RUNNING, false));
    }

    private static Properties properties(String id) {
        if (id.equals("geiger")) return Properties.of().strength(15, 0.25F).noOcclusion();
        Properties p = Properties.of().strength(5, id.equals("machine_well") ? 20 : 10);
        if (id.startsWith("mass_storage") || id.equals("crate_steel")) p.sound(SoundType.METAL);
        if (id.startsWith("heater_") || id.equals("machine_well")) p.noOcclusion();
        return p;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, RUNNING); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return UtilityEntity.create(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide && id.equals("heater_electric")) {
            return createTickerHelper(type, UtilityRegistration.ENTITIES.get(id).get(), (l, p, s, e) -> {
                if (s.getValue(RUNNING) && e.timer == 0) UtilityScreen.hum(l, p, s);
                e.timer = s.getValue(RUNNING) ? 1 : 0;
            });
        }
        if (level.isClientSide || id.equals("crate_steel")) return null;
        return createTickerHelper(type, UtilityRegistration.ENTITIES.get(id).get(), (l, p, s, e) -> e.tick());
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!id.equals("geiger")) return super.getShape(state, level, pos, context);
        return switch (state.getValue(FACING)) {
            case WEST -> box(0, 0, 0, 14, 9, 14.5);
            case EAST -> box(2, 0, 1.5, 16, 9, 16);
            case SOUTH -> box(0, 0, 2, 14.5, 9, 16);
            default -> box(1.5, 0, 0, 16, 9, 14);
        };
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection();
        if (!id.equals("geiger")) facing = facing.getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        for (BlockPos p : UtilityPart.layout(ctx.getClickedPos(), state).keySet()) {
            if (ctx.getLevel().isOutsideBuildHeight(p) || !ctx.getLevel().getBlockState(p).canBeReplaced()) return null;
        }
        return state;
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        if (stack.hasCustomHoverName() && level.getBlockEntity(pos) instanceof UtilityEntity tile) tile.name = stack.getHoverName();
        IPersistentNBT.restoreData(level, pos, stack);
        UtilityPart.layout(pos, state).forEach((p, role) -> {
            level.setBlockAndUpdate(p, UtilityRegistration.PART.get().defaultBlockState().setValue(UtilityPart.ROLE, role));
            if (level.getBlockEntity(p) instanceof UtilityPart.Link link) {
                link.core = pos.immutable();
                link.setChanged();
            }
        });
    }
    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        if (id.equals("machine_well")) PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
        if (id.startsWith("mass_storage")) massStorageInfo(stack, tooltip);
    }

    /** {@code BlockMassStorage.addInformation}: the stored item in gold and "stock / capacity". */
    private void massStorageInfo(ItemStack stack, List<Component> tooltip) {
        var data = net.minecraft.world.item.BlockItem.getBlockEntityData(stack);
        if (data == null) return;
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(3, ItemStack.EMPTY);
        net.minecraft.world.ContainerHelper.loadAllItems(data, items);
        ItemStack type = items.get(1);
        if (type.isEmpty()) return;
        long capacity = switch (id) {
            case "mass_storage_wood" -> 100;
            case "mass_storage" -> 10_000;
            case "mass_storage_desh" -> 100_000;
            default -> 1_000_000;
        };
        tooltip.add(type.getHoverName().copy().withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(String.format(java.util.Locale.US, "%,d / %,d", data.getInt("stack"), capacity)));
    }

    /** {@code MachineOilWell.addInformation(persistent)}: stored power and the two tanks (dead gate, see {@link PersistentInfo}). */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        list.add(Component.literal(BatteryFormat.shortNumber(persistentTag.getLong("power")) + "HE").withStyle(ChatFormatting.GREEN));
        for (int i = 0; i < 2; i++) list.add(PersistentInfo.tankLine(persistentTag, "t" + i));
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (state.is(next.getBlock())) return;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof UtilityEntity tile) {
            if (tile.capacity == 0 && !id.equals("crate_steel")) Containers.dropContents(level, pos, tile);
            for (BlockPos p : UtilityPart.layout(pos, state).keySet()) {
                if (level.getBlockEntity(p) instanceof UtilityPart.Link link && pos.equals(link.core)) {
                    link.core = null;
                    level.removeBlock(p, false);
                }
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moving);
    }
    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && id.equals("crate_steel") && !player.isCreative()
                && level.getBlockEntity(pos) instanceof UtilityEntity crate && SteelCrateItem.oversized(crate.saveWithoutMetadata())) {
            player.displayClientMessage(Component.literal("Warning: Container NBT exceeds 6kB, contents will be ejected!"), false);
            Containers.dropContents(level, pos, crate);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER || !id.equals("heater_electric")) return false;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeaterEntity.Electric heater) heater.toggle();
        return true;
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || id.equals("heater_electric")) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof UtilityEntity tile) {
            if (id.equals("geiger")) {
                tile.sound("techboop", 1);
                RadiationContamination.printGeigerData(player);
            } else NetworkHooks.openScreen(server, tile, buf -> {
                buf.writeBoolean(false);
                buf.writeBlockPos(pos);
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public boolean hasAnalogOutputSignal(BlockState state) {
        return id.equals("geiger") || id.equals("crate_steel") || id.startsWith("mass_storage");
    }
    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof UtilityEntity tile)) return 0;
        if (id.equals("geiger")) return Math.min(15, (int) Math.ceil(tile.radiation() / 5F));
        return tile.capacity > 0 ? tile.signal : AbstractContainerMenu.getRedstoneSignalFromContainer(tile);
    }
    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!id.equals("machine_waste_drum")) return;
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN || !level.getBlockState(pos.relative(d)).is(Blocks.WATER)) continue;
            level.addParticle(ParticleTypes.BUBBLE, pos.getX() + bubble(d.getStepX(), random),
                    pos.getY() + bubble(d.getStepY(), random), pos.getZ() + bubble(d.getStepZ(), random), 0, 0.2, 0);
        }
    }
    private static double bubble(int step, RandomSource random) {
        return step == 0 ? random.nextDouble() : 0.5 + step * (0.5 + random.nextDouble() * 0.125);
    }
}
