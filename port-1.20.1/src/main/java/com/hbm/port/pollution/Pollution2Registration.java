package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the pollution2 slice: the lead-poisoning effect ({@code HbmPotion.lead}) and
 * the {@code hbm:pollution_sync} channel behind the soot fog.
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} from its constructor. The client fog
 * handlers are chained on the client only, exactly like the overlay slice.</p>
 */
public final class Pollution2Registration {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HbmPort.MOD_ID);

    /** {@code HbmPotion.lead}: harmful, 0x767682; see {@link LeadMobEffect}. */
    public static final RegistryObject<MobEffect> LEAD_EFFECT = EFFECTS.register("lead", LeadMobEffect::new);

    private static boolean registered;

    private Pollution2Registration() { }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        EFFECTS.register(modBus);
        PollutionSyncNetwork.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            PollutionFogClient.register();
        }
    }

    /** The registered lead effect by id, or {@code null} before registration / without the slice. */
    @Nullable
    public static MobEffect leadEffect() {
        ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, "lead");
        return BuiltInRegistries.MOB_EFFECT.containsKey(id) ? BuiltInRegistries.MOB_EFFECT.get(id) : null;
    }
}
