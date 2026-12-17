package com.hbm.port.entity.mob2.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob2.Mob2Registration;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only self-subscribed registration of the mobs2 renderers and their box-model layers.
 * Mirrors the original {@code ClientProxy} mappings: MaskMan, Duck, Quackos, Pigeon, FBI,
 * FBI Drone, RAD Beast, Plastic Bag, Undead Soldier, Mass, Hunter Chopper, UFO, Siege Laser,
 * Chopper Mine, Boxcar, Torpedo and Duchess Gambit.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Mob2Client {
    public static final ModelLayerLocation PIGEON_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "pigeon"), "main");
    public static final ModelLayerLocation CHOPPER_MINE_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "chopper_mine"), "main");
    public static final ModelLayerLocation RAD_BEAST_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "rad_beast"), "main");
    public static final ModelLayerLocation HUNTER_CHOPPER_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "hunter_chopper"), "main");

    private Mob2Client() { }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PIGEON_LAYER, PigeonModel::createLayer);
        event.registerLayerDefinition(CHOPPER_MINE_LAYER, ChopperMineModel::createLayer);
        event.registerLayerDefinition(RAD_BEAST_LAYER, RadBeastModel::createLayer);
        event.registerLayerDefinition(HUNTER_CHOPPER_LAYER, HunterChopperModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Mob2Registration.MASK_MAN.get(), RenderMaskMan::new);
        event.registerEntityRenderer(Mob2Registration.DUCK.get(), RenderDuck::new);
        event.registerEntityRenderer(Mob2Registration.QUACKOS.get(), RenderQuackos::new);
        event.registerEntityRenderer(Mob2Registration.PIGEON.get(), RenderPigeon::new);
        event.registerEntityRenderer(Mob2Registration.FBI.get(), RenderFBI::new);
        event.registerEntityRenderer(Mob2Registration.FBI_DRONE.get(), RenderDrone::new);
        event.registerEntityRenderer(Mob2Registration.RAD_BEAST.get(), RenderRADBeast::new);
        event.registerEntityRenderer(Mob2Registration.PLASTIC_BAG.get(), RenderPlasticBag::new);
        event.registerEntityRenderer(Mob2Registration.UNDEAD_SOLDIER.get(), RenderUndeadSoldier::new);
        event.registerEntityRenderer(Mob2Registration.GHOST.get(), RenderGhost::new);
        event.registerEntityRenderer(Mob2Registration.MASS.get(), RenderMass::new);
        event.registerEntityRenderer(Mob2Registration.SIEGE_LASER.get(), RenderSiegeLaser::new);
        event.registerEntityRenderer(Mob2Registration.HUNTER_CHOPPER.get(), RenderHunterChopper::new);
        event.registerEntityRenderer(Mob2Registration.UFO.get(), RenderUFO::new);
        event.registerEntityRenderer(Mob2Registration.CHOPPER_MINE.get(), RenderChopperMine::new);
        event.registerEntityRenderer(Mob2Registration.BOXCAR.get(), RenderBoxcar::new);
        event.registerEntityRenderer(Mob2Registration.TORPEDO.get(), RenderTorpedo::new);
        event.registerEntityRenderer(Mob2Registration.BOMBER.get(), RenderBomber::new);
        event.registerEntityRenderer(Mob2Registration.DUCHESS_GAMBIT.get(), RenderDuchessGambit::new);
    }
}
