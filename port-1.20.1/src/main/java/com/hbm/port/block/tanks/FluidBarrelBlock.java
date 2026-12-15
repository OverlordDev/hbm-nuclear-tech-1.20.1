package com.hbm.port.block.tanks;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Amat;
import com.hbm.port.machine.storage.BarrelBlock;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

public final class FluidBarrelBlock extends BarrelBlock {
    public final int capacity;

    FluidBarrelBlock(int capacity, SoundType sound) {
        super(Properties.of().strength(2, 5).sound(sound).noOcclusion().requiresCorrectToolForDrops());
        this.capacity = capacity;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BarrelEntity(TanksRegistration.BARREL.get(), pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, TanksRegistration.BARREL.get(), BarrelEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (this == TanksRegistration.CORRODED.get()) return InteractionResult.PASS;
        return super.use(state, level, pos, player, hand, hit);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (this == TanksRegistration.CORRODED.get() && !next.is(this)) level.removeBlockEntity(pos);
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BarrelEntity barrel && barrel.tank.getFill() > 0) {
            for (ItemStack stack : drops) if (stack.is(asItem())) {
                CompoundTag data = stack.getOrCreateTagElement("persistent");
                barrel.tank.writeToNBT(data, "tank");
                data.putShort("mode", barrel.getMode());
            }
        }
        return drops;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        CompoundTag data = stack.getTagElement("persistent");
        if (data != null && level.getBlockEntity(pos) instanceof BarrelEntity barrel) {
            barrel.tank.readFromNBT(data, "tank");
            barrel.setMode(data.getShort("nbt")); // TileEntityBarrel.readNBT reads a different key than writeNBT.
        }
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> text, TooltipFlag flag) {
        text.add(Component.literal(String.format(Locale.US, "Capacity: %,dmB", capacity)).withStyle(ChatFormatting.AQUA));
        if (this == TanksRegistration.CORRODED.get()) text.add(Component.literal("Leaky").withStyle(ChatFormatting.RED));
        else {
            boolean plastic = this == TanksRegistration.PLASTIC.get();
            boolean magnetic = this == TanksRegistration.MAGNETIC.get();
            text.add(storage(!plastic, "hot fluids"));
            text.add(storage(!plastic, plastic ? "corrosive fluids" : "highly corrosive fluids"));
            text.add(storage(magnetic, "antimatter"));
        }
        CompoundTag data = stack.getTagElement("persistent");
        if (data != null) text.add(Component.literal(data.getInt("tank") + "/" + capacity + "mB ")
                .append(Component.translatable(HbmFluids.fromId(data.getInt("tank_type")).getUnlocalizedName())).withStyle(ChatFormatting.YELLOW));
    }

    private Component storage(boolean allowed, String fluid) {
        return Component.literal((allowed ? "Can store " : "Cannot store ") + fluid).withStyle(allowed ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
    }

    public static void react(BarrelEntity barrel, RandomSource random) {
        Level level = barrel.getLevel();
        BlockPos pos = barrel.getBlockPos();
        BlockState state = barrel.getBlockState();
        HbmFluid type = barrel.tank.getTankType();
        FT_Corrosive corrosive = type.getTrait(FT_Corrosive.class);
        if (!state.is(TanksRegistration.MAGNETIC.get()) && type.hasTrait(FT_Amat.class)) {
            level.destroyBlock(pos, false);
            level.explode(null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5, true, Level.ExplosionInteraction.BLOCK);
        } else if (state.is(TanksRegistration.PLASTIC.get()) && (corrosive != null || type.getTemperature() >= 100)) {
            level.destroyBlock(pos, false);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, 1);
        } else if (state.is(TanksRegistration.CORRODED.get())) {
            if (random.nextInt(3) == 0) {
                barrel.tank.setFill(barrel.tank.getFill() - 1);
                barrel.setChanged();
                FluidTrait.onRelease(level, pos, type, FluidTrait.FluidReleaseType.SPILL, 1);
            }
            if (random.nextInt(3600) == 0) level.destroyBlock(pos, false);
        } else if (state.is(BarrelRegistration.BARREL_STEEL.get()) && corrosive != null && corrosive.isHighlyCorrosive()) {
            level.setBlockAndUpdate(pos, TanksRegistration.CORRODED.get().defaultBlockState());
            if (level.getBlockEntity(pos) instanceof BarrelEntity replacement) {
                replacement.setTankType(type);
                replacement.tank.setFill(barrel.tank.getFill());
            }
        }
    }
}
