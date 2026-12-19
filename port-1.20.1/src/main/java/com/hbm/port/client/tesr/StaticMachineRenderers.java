package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * World renderers for the machines whose 1.7.10 special renderers were never ported and which
 * therefore stood in the world as a steel cube. Every machine is drawn in its rest pose, with
 * the facing rotations of the original renderer; moving parts and item displays are left out.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StaticMachineRenderers {
    private StaticMachineRenderers() { }

    @FunctionalInterface
    private interface Pose {
        void apply(PoseStack pose);
    }

    /** One draw call: {@code part} null draws the whole mesh. */
    private record Draw(TesrObjMesh mesh, String part, ResourceLocation texture, Pose pose) { }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        // The large launch pad has an animated erector, so it needs a dynamic renderer.
        event.registerBlockEntityRenderer(
                com.hbm.port.missile.Missile3Registration.LAUNCH_PAD_LARGE_ENTITY.get(), LaunchPadLargeRenderer::new);
        event.registerBlockEntityRenderer(
                com.hbm.port.missile.MissileRegistration.LAUNCH_PAD_ENTITY.get(), LaunchPadRenderer::new);
        event.registerBlockEntityRenderer(
                com.hbm.port.machine.satellite.SatelliteRegistration.RADAR_ENTITY.get(), RadarRenderer::new);
        event.registerBlockEntityRenderer(
                com.hbm.port.missile.assembly.MissileAssemblyRegistration.ASSEMBLY_ENTITY.get(),
                MissileAssemblyRenderer::new);
        add(event, "machine_excavator", facing(180, 0, 270, 90).then(p -> p.translate(0, -3, 0)),
                parts("machines/mining_drill", "textures/models/machines/mining_drill.png",
                        "Main", "Crusher1", "Crusher2", "Drillbit", "Shaft"));

        List<Draw> factory = new ArrayList<>();
        String factoryModel = "machines/assembly_factory";
        String factoryTex = "textures/models/machines/assembly_factory.png";
        factory.addAll(parts(factoryModel, factoryTex, "Base"));
        factory.addAll(parts(factoryModel, factoryTex, p -> p.translate(0.5, 0, 0),
                "Slider1", "ArmLower1", "ArmUpper1", "Head1", "Striker1",
                "Slider4", "ArmLower4", "ArmUpper4", "Head4", "Striker4", "Blade4"));
        factory.addAll(parts(factoryModel, factoryTex, p -> p.translate(-0.5, 0, 0),
                "Slider2", "ArmLower2", "ArmUpper2", "Head2", "Striker2", "Blade2",
                "Slider3", "ArmLower3", "ArmUpper3", "Head3", "Striker3"));
        add(event, "machine_assembly_factory", turned(90, 0, 180, 90, 270), factory);

        List<Draw> annihilator = new ArrayList<>();
        annihilator.addAll(parts("machines/annihilator", "textures/models/machines/annihilator.png",
                "Annihilator", "Roller"));
        annihilator.addAll(parts("machines/annihilator", "textures/models/machines/annihilator_belt.png", "Belt"));
        add(event, "machine_annihilator", turned(90, 0, 180, 90, 270), annihilator);

        add(event, "machine_zirnox", facing(90, 270, 180, 0),
                List.of(whole("models/zirnox.obj", "textures/models/zirnox.png")));
        add(event, "machine_catalytic_reformer", facing(90, 270, 180, 0),
                List.of(whole("models/machines/catalytic_reformer.obj", "textures/models/machines/catalytic_reformer.png")));
        add(event, "machine_soldering_station", facing(90, 270, 180, 0).then(p -> p.translate(-0.5, 0, 0.5)),
                List.of(whole("models/machines/soldering_station.obj", "textures/models/machines/soldering_station.png")));
        add(event, "machine_diesel", facing(90, 270, 180, 0),
                parts("machines/dieselgen", "textures/models/machines/dieselgen.png", "Generator", "Engine"));

        List<Draw> fracking = new ArrayList<>();
        fracking.add(whole("models/machines/fracking_tower.obj", "textures/models/machines/fracking_tower.png"));
        fracking.addAll(parts("blocks/pipe_neo", "textures/blocks/pipe_silver.png", p -> p.translate(0, 0.5, 0),
                "pX", "nX", "pZ", "nZ"));
        add(event, "machine_fracking_tower", facing(180, 180, 180, 180), fracking);

        add(event, "machine_radar_large", facing(180, 180, 180, 180),
                parts("machines/radar_large", "textures/models/machines/radar_large.png", "Radar", "Dish"));
        add(event, "radar_screen", facing(90, 270, 180, 0),
                List.of(whole("models/machines/radar_screen.obj", "textures/models/machines/radar_screen.png")));

        add(event, "machine_boiler", facing(180, 0, 270, 90),
                List.of(whole("models/machines/boiler.obj", "textures/models/machines/boiler.png")));

        add(event, "pump_steam", facing(270, 90, 0, 180), pump("textures/models/machines/pump_steam.png"));
        add(event, "pump_electric", facing(270, 90, 0, 180), pump("textures/models/machines/pump_electric.png"));

        add(event, "fusion_plasma_forge", turned(90, 90, 270, 180, 0),
                parts("fusion/plasma_forge", "textures/models/fusion/plasma_forge.png", "Body",
                        "SliderStriker", "ArmLowerStriker", "ArmUpperStriker", "StrikerMount",
                        "StrikerRight", "PistonRight", "StrikerLeft", "PistonLeft",
                        "SliderJet", "ArmLowerJet", "ArmUpperJet", "Jet"));
    }

    private static List<Draw> pump(String texture) {
        List<Draw> out = new ArrayList<>();
        out.addAll(parts("machines/pump", texture, "Base"));
        out.addAll(parts("machines/pump", texture, p -> {
            p.translate(0, 2.25, 0);
            TesrRenderer.rotZ(p, -90);
            p.translate(0, -2.25, 0);
        }, "Rotor"));
        out.addAll(parts("machines/pump", texture, p -> {
            p.translate(0, -0.5607, 0);
            p.translate(0, 4.75, 0);
            TesrRenderer.rotZ(p, 14.48);
            p.translate(0, -4.75, 0);
        }, "Arms"));
        out.addAll(parts("machines/pump", texture, p -> p.translate(0, -0.5607, 0), "Piston"));
        return out;
    }

    /** Degrees about Y for a north, south, west and east facing core, plus an optional last step. */
    private record Facing(int base, int north, int south, int west, int east, Pose after) {
        Facing then(Pose next) {
            return new Facing(this.base, this.north, this.south, this.west, this.east, next);
        }
    }

    private static Facing facing(int north, int south, int west, int east) {
        return turned(0, north, south, west, east);
    }

    private static Facing turned(int base, int north, int south, int west, int east) {
        return new Facing(base, north, south, west, east, p -> { });
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
    }

    private static Draw whole(String model, String texture) {
        return new Draw(TesrObjMesh.get(model), null, id(texture), p -> { });
    }

    private static List<Draw> parts(String model, String texture, String... names) {
        return parts(model, texture, p -> { }, names);
    }

    private static List<Draw> parts(String model, String texture, Pose pose, String... names) {
        List<Draw> out = new ArrayList<>();
        for (String name : names) {
            out.add(new Draw(TesrObjMesh.get("models/" + model + ".obj"), name, id(texture), pose));
        }
        return out;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(EntityRenderersEvent.RegisterRenderers event, String path, Facing facing,
            List<Draw> draws) {
        BlockEntityType<?> type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(id(path));
        if (type == null) throw new IllegalStateException("No block entity type hbm:" + path);
        event.registerBlockEntityRenderer((BlockEntityType) type,
                context -> (BlockEntityRenderer) new Renderer(facing, draws));
    }

    private static final class Renderer extends TesrRenderer<BlockEntity> {
        private final Facing facing;
        private final List<Draw> draws;

        Renderer(Facing facing, List<Draw> draws) {
            this.facing = facing;
            this.draws = draws;
        }

        @Override
        public void render(BlockEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
                int light, int overlay) {
            Direction dir = tile.getBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                    ? tile.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            if (this.facing.base() != 0) rotY(pose, this.facing.base());
            faceY(pose, dir, this.facing.north(), this.facing.south(), this.facing.west(), this.facing.east());
            this.facing.after().apply(pose);
            for (Draw draw : this.draws) {
                pose.pushPose();
                draw.pose().apply(pose);
                if (draw.part() == null) all(draw.mesh(), pose, buffers, draw.texture(), light, overlay);
                else part(draw.mesh(), draw.part(), pose, buffers, draw.texture(), light, overlay);
                pose.popPose();
            }
            pose.popPose();
        }
    }
}
