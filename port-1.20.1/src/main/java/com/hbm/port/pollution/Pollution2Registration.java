package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the pollution2 slice: the lead-poisoning effect ({@code HbmPotion.lead}) and
 * the {@code hbm:pollution_sync} channel behind the soot fog.
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * guarded {@link #register(IEventBus)} entry point; the {@code registered} guard makes the merge
 * call ({@code Pollution2Registration.register(modBus)} in the {@code HbmPort} constructor)
 * harmless. The client fog handlers are chained on the client only, exactly like the overlay
 * slice.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Pollution2Registration {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, HbmPort.MOD_ID);

    /** {@code HbmPotion.lead}: harmful, 0x767682; see {@link LeadMobEffect}. */
    public static final RegistryObject<MobEffect> LEAD_EFFECT = EFFECTS.register("lead", LeadMobEffect::new);

    private static boolean registered;

    private Pollution2Registration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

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
