package com.hbm.port.block.fluids3;

import com.hbm.port.HbmPort;
import com.hbm.port.block.fluids3.Fluids3Registration.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Fluids3Client {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Kind kind : Kind.values()) {
                if (!kind.lava() && kind != Kind.CORIUM && kind != Kind.SCHRABIDIC) {
                    ItemBlockRenderTypes.setRenderLayer(kind.fluid.get(), RenderType.translucent());
                }
            }
        });
    }

    static void fog(double x, double y, double z) {
        var particle = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.MYCELIUM, x, y, z, 0, 0, 0);
        if (particle != null) particle.setColor(0, 1, 1);
    }

    private Fluids3Client() { }
}
