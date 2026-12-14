package com.hbm.port.block.barbwire;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class BarbedWire extends WebBlock {
    enum Kind { PLAIN, ACID, FIRE, POISON, ULTRADEATH, WITHER }
    static final ResourceKey<DamageType> PC = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, "pc"));
    static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private final Kind kind;

    BarbedWire(Kind kind) {
        super(BarbwireRegistration.iron(5, 10).noCollission());
        this.kind = kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.15, 0.1, 0.15));
        if (level.isClientSide) return;
        if (kind == Kind.ULTRADEATH) entity.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PC)), 5);
        else entity.hurt(level.damageSources().cactus(), 2);
        if (kind == Kind.FIRE) entity.setSecondsOnFire(1);
        if (!(entity instanceof LivingEntity living)) return;
        switch (kind) {
            case POISON -> living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2));
            case WITHER -> living.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 4));
            case ULTRADEATH -> living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 100, 9));
            case ACID -> {
                if (living instanceof Player player) {
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        if (slot.isArmor()) player.getItemBySlot(slot).hurtAndBreak(1, player, p -> p.broadcastBreakEvent(slot));
                    }
                }
            }
            default -> { }
        }
    }
}
