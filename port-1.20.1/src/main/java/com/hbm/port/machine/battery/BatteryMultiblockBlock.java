package com.hbm.port.machine.battery;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import com.hbm.port.api.persist.IPersistentInfoProvider;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.persist.PersistentInfo;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import java.math.BigInteger;
import java.util.Locale;

/**
 * Shared core block of the battery socket, the FEnSU and the BAT9000: facing, placement of the
 * dummyable volume, content drops and shell teardown. Subclasses add their block entity, ticker,
 * GUI and (for the BAT9000) the fluid-identifier interaction.
 */
public abstract class BatteryMultiblockBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final BatteryLayout.Kind kind;

    protected BatteryMultiblockBlock(BatteryLayout.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public BatteryLayout.Kind kind() { return this.kind; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = BatteryLayout.coreFromAnchor(this.kind, context.getClickedPos(), facing);
        if (!BatteryLayout.canPlace(context.getLevel(), this.kind, core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = BatteryLayout.coreFromAnchor(this.kind, pos, facing);
        level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        BatteryMultiblocks.createParts(level, this.kind, core, facing);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, @Nullable Player player, List<Component> list, boolean ext) {
        if (this.kind == BatteryLayout.Kind.REDD) {
            // MachineBatteryREDD.addInformation(persistent): the stored BigInteger charge.
            if (persistentTag.contains("power")) {
                list.add(Component.literal(String.format(Locale.US, "%,d", new BigInteger(persistentTag.getByteArray("power"))) + " HE").withStyle(ChatFormatting.YELLOW));
            }
        } else if (this.kind == BatteryLayout.Kind.TANK) {
            // MachineBigAssTank9000.addInformation(persistent): the stored tank contents.
            list.add(PersistentInfo.tankLine(persistentTag, "tank"));
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Container container) {
                Containers.dropContents(level, pos, container);
            }
            if (!level.isClientSide) BatteryMultiblocks.dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
