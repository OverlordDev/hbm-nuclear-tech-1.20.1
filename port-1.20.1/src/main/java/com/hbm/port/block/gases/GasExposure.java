package com.hbm.port.block.gases;

import com.hbm.port.config.HbmConfig;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Per-living-entity asbestos and black-lung counters, the capability replacement for those two
 * fields of {@code HbmLivingProps} (saved under the same keys {@code hfr_asbestos} and
 * {@code hfr_blacklung}).
 *
 * <p>Exact original values: {@code maxAsbestos = 60 * 60 * 20 = 72000}, reaching it resets the
 * counter to 0 and deals 1000 bypassing {@code asbestos} damage; {@code maxBlacklung =
 * 2 * 60 * 60 * 20 = 144000}, reaching it resets to 0 and deals 1000 bypassing
 * {@code blacklung} damage. Both counters are unbounded below the threshold, like the original.
 * The original {@code RadiationConfig.disableAsbestos}/{@code disableCoal} switches are now read
 * from {@code HbmConfig} (both default false); the {@code DISABLE_*} constants keep the original
 * defaults for callers that reference them.</p>
 *
 * <p>1.20.1 substitutions: the capability is attached to every living entity under
 * {@code hbm:gas_exposure}; the original {@code PlayerInformPacket} gas-hazard overlay
 * (3000 ms, red, {@code info.asbestos}/{@code info.coaldust}) is sent as a red action-bar message
 * to a server player. Client HUD sync and the herbal pill's asbestos reset are outside this
 * slice.</p>
 */
public final class GasExposure implements ICapabilitySerializable<CompoundTag> {
    public static final String NBT_ASBESTOS = "hfr_asbestos";
    public static final String NBT_BLACKLUNG = "hfr_blacklung";
    public static final int MAX_ASBESTOS = 60 * 60 * 20;
    public static final int MAX_BLACKLUNG = 2 * 60 * 60 * 20;
    public static final boolean DISABLE_ASBESTOS = false;
    public static final boolean DISABLE_COAL = false;

    /** {@code RadiationConfig.disableAsbestos} from the central config (default false). */
    public static boolean asbestosDisabled() { return DISABLE_ASBESTOS || HbmConfig.disableAsbestos(); }

    /** {@code RadiationConfig.disableCoal} from the central config (default false). */
    public static boolean coalDisabled() { return DISABLE_COAL || HbmConfig.disableCoal(); }

    public static final Capability<GasExposure> CAPABILITY =
            CapabilityManager.get(new CapabilityToken<>() { });

    private int asbestos;
    private int blacklung;

    @Nullable
    public static GasExposure get(Entity entity) {
        if (entity == null) return null;
        return entity.getCapability(CAPABILITY).orElse(null);
    }

    /** {@code HbmLivingProps.getAsbestos}. */
    public static int getAsbestos(LivingEntity entity) {
        if (asbestosDisabled()) return 0;
        GasExposure data = get(entity);
        return data == null ? 0 : data.asbestos;
    }

    /** {@code HbmLivingProps.setAsbestos}: threshold resets to 0 and deals 1000 damage. */
    public static void setAsbestos(LivingEntity entity, int amount) {
        if (asbestosDisabled()) return;
        GasExposure data = get(entity);
        if (data == null) return;
        data.asbestos = amount;
        if (amount >= MAX_ASBESTOS) {
            data.asbestos = 0;
            entity.hurt(GasDamage.asbestos(entity.level()), 1000F);
        }
    }

    /** {@code HbmLivingProps.incrementAsbestos}. */
    public static void incrementAsbestos(LivingEntity entity, int amount) {
        if (asbestosDisabled()) return;
        setAsbestos(entity, getAsbestos(entity) + amount);
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("info.asbestos").withStyle(ChatFormatting.RED), true);
        }
    }

    /** {@code HbmLivingProps.getBlackLung}. */
    public static int getBlackLung(LivingEntity entity) {
        if (coalDisabled()) return 0;
        GasExposure data = get(entity);
        return data == null ? 0 : data.blacklung;
    }

    /** {@code HbmLivingProps.setBlackLung}: threshold resets to 0 and deals 1000 damage. */
    public static void setBlackLung(LivingEntity entity, int amount) {
        if (coalDisabled()) return;
        GasExposure data = get(entity);
        if (data == null) return;
        data.blacklung = amount;
        if (amount >= MAX_BLACKLUNG) {
            data.blacklung = 0;
            entity.hurt(GasDamage.blacklung(entity.level()), 1000F);
        }
    }

    /** {@code HbmLivingProps.incrementBlackLung}. */
    public static void incrementBlackLung(LivingEntity entity, int amount) {
        if (coalDisabled()) return;
        setBlackLung(entity, getBlackLung(entity) + amount);
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("info.coaldust").withStyle(ChatFormatting.RED), true);
        }
    }

    public int asbestos() { return this.asbestos; }
    public int blacklung() { return this.blacklung; }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == CAPABILITY ? LazyOptional.of(() -> this).cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(NBT_ASBESTOS, this.asbestos);
        tag.putInt(NBT_BLACKLUNG, this.blacklung);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.asbestos = tag.getInt(NBT_ASBESTOS);
        this.blacklung = tag.getInt(NBT_BLACKLUNG);
    }
}
