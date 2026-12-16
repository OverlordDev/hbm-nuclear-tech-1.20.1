package com.hbm.port.machine.storage;

import com.hbm.port.api.fluid.HbmFluid;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import com.hbm.port.api.persist.IPersistentInfoProvider;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.persist.PersistentInfo;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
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
 * Port of {@code BlockFluidBarrel} for {@code barrel_steel}: a 12/16 wide, full height block.
 *
 * <p>The 1.7.10 block used an ISBRH/TESR for the barrel model and the hazard diamond; the port
 * uses the static cube model over the original texture (deviation documented). The interaction is
 * unchanged: sneaking with a fluid identifier sets the tank type and reports it, any other right
 * click opens the 176 x 166 barrel GUI. Comparator output follows
 * {@code TileEntityBarrel.getComparatorPower}.</p>
 */
public class BarrelBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    private static final VoxelShape SHAPE = Shapes.box(2D / 16D, 0D, 2D / 16D, 14D / 16D, 1D, 14D / 16D);

    public BarrelBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BarrelEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, BarrelRegistration.BARREL_ENTITY.get(), BarrelEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof BarrelEntity barrel)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof ItemFluidIdentifier identifier) {
                HbmFluid type = ItemFluidIdentifier.getPrimary(held);
                barrel.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!").withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }

        player.openMenu(barrel);
        return InteractionResult.CONSUME;
    }

    /** {@code BlockFluidBarrel.onBlockPlacedBy}: restore the carried tank after placement. */
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        IPersistentNBT.restoreData(level, pos, stack);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code BlockFluidBarrel.addInformation(persistent)}: the stored tank contents. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, @Nullable Player player, List<Component> list, boolean ext) {
        list.add(PersistentInfo.tankLine(persistentTag, "tank"));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof BarrelEntity barrel) {
            Containers.dropContents(level, pos, barrel);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BarrelEntity barrel ? barrel.getComparatorPower() : 0;
    }
}
