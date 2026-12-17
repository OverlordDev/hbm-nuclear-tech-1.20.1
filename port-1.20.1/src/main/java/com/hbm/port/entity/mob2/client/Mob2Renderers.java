package com.hbm.port.entity.mob2.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob2.EntityBomber;
import com.hbm.port.entity.mob2.EntityBoxcar;
import com.hbm.port.entity.mob2.EntityChopperMine;
import com.hbm.port.entity.mob2.EntityDuchessGambit;
import com.hbm.port.entity.mob2.EntityFBI;
import com.hbm.port.entity.mob2.EntityFBIDrone;
import com.hbm.port.entity.mob2.EntityGhost;
import com.hbm.port.entity.mob2.EntityPigeon;
import com.hbm.port.entity.mob2.EntityPlasticBag;
import com.hbm.port.entity.mob2.EntityQuackos;
import com.hbm.port.entity.mob2.EntityRADBeast;
import com.hbm.port.entity.mob2.EntitySiegeLaser;
import com.hbm.port.entity.mob2.EntityTorpedo;
import com.hbm.port.entity.mob2.EntityUFO;
import com.hbm.port.entity.mob2.EntityUndeadSoldier;
import com.hbm.port.entity.mob2.EntityDuck;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Random;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import org.joml.Quaternionf;

/** Client-only renderers for the mobs2 entities (package-private top-level classes). */
final class RenderFBI extends HumanoidMobRenderer<EntityFBI, HumanoidModel<EntityFBI>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/entity/fbi.png");

    RenderFBI(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityFBI entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityFBI entity, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        this.getModel().rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
        super.render(entity, yaw, partial, poses, buffers, light);
    }
}

final class RenderRADBeast extends MobRenderer<EntityRADBeast, RadBeastModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/radbeast.png");

    RenderRADBeast(EntityRendererProvider.Context context) {
        super(context, new RadBeastModel(context.bakeLayer(Mob2Client.RAD_BEAST_LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityRADBeast entity) {
        return TEXTURE;
    }
}

class RenderDuck extends ChickenRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/entity/duck.png");

    RenderDuck(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.3F;
    }

    @Override
    public ResourceLocation getTextureLocation(Chicken entity) {
        return TEXTURE;
    }
}

final class RenderQuackos extends RenderDuck {
    RenderQuackos(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 7.5F;
    }

    @Override
    protected void scale(Chicken entity, PoseStack poses, float partial) {
        poses.scale(25.0F, 25.0F, 25.0F);
    }
}

final class RenderPigeon extends MobRenderer<EntityPigeon, PigeonModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/entity/pigeon.png");

    RenderPigeon(EntityRendererProvider.Context context) {
        super(context, new PigeonModel(context.bakeLayer(Mob2Client.PIGEON_LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityPigeon entity) {
        return TEXTURE;
    }

    @Override
    protected float getBob(EntityPigeon entity, float partial) {
        float f1 = entity.prevFallTime + (entity.fallTime - entity.prevFallTime) * partial;
        float f2 = entity.prevDest + (entity.dest - entity.prevDest) * partial;
        return (Mth.sin(f1) + 1.0F) * f2;
    }
}

final class RenderPlasticBag extends EntityRenderer<EntityPlasticBag> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/plasticbag.png");
    private static Mob2ObjMesh mesh;

    RenderPlasticBag(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    private static Mob2ObjMesh mesh() {
        if (mesh == null) mesh = Mob2ObjMesh.load("models/mobs/plasticbag.obj");
        return mesh;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityPlasticBag entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityPlasticBag bag, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        float body = Mth.rotLerp(partial, bag.yRotO, bag.getYRot());
        float pitch = Mth.rotLerp(partial, bag.xRotO, bag.getXRot());
        poses.mulPose(Axis.YP.rotationDegrees(body + 90.0F));
        poses.mulPose(Axis.ZP.rotationDegrees(pitch - 90.0F));
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        mesh().drawAll(poses.last(), buffer, light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poses.popPose();
        super.render(bag, yaw, partial, poses, buffers, light);
    }
}

final class RenderGhost extends HumanoidMobRenderer<EntityGhost, HumanoidModel<EntityGhost>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/entity/ghost.png");

    RenderGhost(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityGhost entity) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(EntityGhost entity, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(TEXTURE);
    }
}

final class RenderUndeadSoldier extends MobRenderer<EntityUndeadSoldier, HumanoidModel<EntityUndeadSoldier>> {
    private static final ResourceLocation ZOMBIE =
            new ResourceLocation("textures/entity/zombie/zombie.png");
    private static final ResourceLocation SKELETON =
            new ResourceLocation("textures/entity/skeleton/skeleton.png");
    private final HumanoidModel<EntityUndeadSoldier> zombieModel;
    private final HumanoidModel<EntityUndeadSoldier> skeletonModel;

    RenderUndeadSoldier(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
        this.zombieModel = this.model;
        this.skeletonModel = new HumanoidModel<>(context.bakeLayer(ModelLayers.SKELETON));
    }

    @Override
    public ResourceLocation getTextureLocation(EntityUndeadSoldier entity) {
        return entity.getSoldierType() == EntityUndeadSoldier.TYPE_SKELETON ? SKELETON : ZOMBIE;
    }

    @Override
    public void render(EntityUndeadSoldier entity, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        this.model = entity.getSoldierType() == EntityUndeadSoldier.TYPE_SKELETON
                ? this.skeletonModel : this.zombieModel;
        super.render(entity, yaw, partial, poses, buffers, light);
    }
}

final class RenderUFO extends EntityRenderer<EntityUFO> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(HbmPort.MOD_ID, "textures/entity/ufo.png");
    private static Mob2ObjMesh mesh;

    RenderUFO(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    private static Mob2ObjMesh mesh() {
        if (mesh == null) mesh = Mob2ObjMesh.load("models/mobs/ufo.obj");
        return mesh;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityUFO entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityUFO ufo, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.translate(0.0D, 1.0D, 0.0D);
        if (!ufo.isAlive()) {
            float tilt = ufo.deathTime + 30.0F + partial;
            poses.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(tilt), 1F, 0F, 1F));
        }
        double rot = (ufo.tickCount + partial) * 5.0D % 360.0D;
        poses.mulPose(Axis.YP.rotationDegrees((float) rot));
        poses.scale(2.0F, 2.0F, 2.0F);
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        mesh().drawAll(poses.last(), buffer, light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poses.popPose();
        super.render(ufo, yaw, partial, poses, buffers, light);
    }
}

final class RenderDrone extends EntityRenderer<EntityFBIDrone> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/entity/quadcopter.png");
    private static Mob2ObjMesh mesh;

    RenderDrone(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    private static Mob2ObjMesh mesh() {
        if (mesh == null) mesh = Mob2ObjMesh.load("models/mobs/quadcopter.obj");
        return mesh;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityFBIDrone entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityFBIDrone drone, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.translate(0.0D, 0.25D, 0.0D);
        Random rand = new Random(drone.getId());
        poses.mulPose(Axis.YP.rotationDegrees((float) (rand.nextDouble() * 360.0D)));
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        mesh().drawAll(poses.last(), buffer, light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poses.popPose();
        super.render(drone, yaw, partial, poses, buffers, light);
    }
}

final class RenderSiegeLaser extends EntityRenderer<EntitySiegeLaser> {
    RenderSiegeLaser(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySiegeLaser entity) {
        return new ResourceLocation(HbmPort.MOD_ID, "textures/entity/shrapnel.png");
    }

    @Override
    public void render(EntitySiegeLaser laser, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        float body = Mth.rotLerp(partial, laser.yRotO, laser.getYRot());
        float pitch = Mth.rotLerp(partial, laser.xRotO, laser.getXRot());
        poses.mulPose(Axis.YP.rotationDegrees(body - 90.0F));
        poses.mulPose(Axis.ZP.rotationDegrees(pitch + 180.0F));
        poses.scale(-0.5F, 0.25F, 0.25F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        int color = laser.getColor();
        float r = ((color >> 16) & 0xFF) / 255F;
        float g = ((color >> 8) & 0xFF) / 255F;
        float b = (color & 0xFF) / 255F;
        tri(buffer, poses, 6, 0, 0, 3, -1, -1, 3, 1, -1, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 6, 0, 0, 3, -1, 1, 3, 1, 1, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 6, 0, 0, 3, -1, -1, 3, -1, 1, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 6, 0, 0, 3, 1, -1, 3, 1, 1, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 6, 0, 0, 4, -0.5F, -0.5F, 4, 0.5F, -0.5F, r, g, b, 1F, 1F, 1F);
        tri(buffer, poses, 6, 0, 0, 4, -0.5F, 0.5F, 4, 0.5F, 0.5F, r, g, b, 1F, 1F, 1F);
        tri(buffer, poses, 6, 0, 0, 4, -0.5F, -0.5F, 4, -0.5F, 0.5F, r, g, b, 1F, 1F, 1F);
        tri(buffer, poses, 6, 0, 0, 4, 0.5F, -0.5F, 4, 0.5F, 0.5F, r, g, b, 1F, 1F, 1F);
        tri(buffer, poses, 4, 0.5F, -0.5F, 4, 0.5F, 0.5F, 0, 0.5F, 0.5F, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 4, 0.5F, -0.5F, 0, 0.5F, 0.5F, 0, 0.5F, -0.5F, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 4, -0.5F, -0.5F, 4, -0.5F, 0.5F, 0, -0.5F, 0.5F, r, g, b, 1F, 0F, 0F);
        tri(buffer, poses, 4, -0.5F, -0.5F, 0, -0.5F, 0.5F, 0, -0.5F, -0.5F, r, g, b, 1F, 0F, 0F);
        poses.popPose();
        super.render(laser, yaw, partial, poses, buffers, light);
    }

    private static void tri(VertexConsumer buffer, PoseStack poses, float x1, float y1, float z1,
                            float x2, float y2, float z2, float x3, float y3, float z3,
                            float r, float g, float b, float a1, float a2, float a3) {
        vertex(buffer, poses, x1, y1, z1, r, g, b, a1);
        vertex(buffer, poses, x2, y2, z2, r, g, b, a2);
        vertex(buffer, poses, x3, y3, z3, r, g, b, a3);
    }

    private static void vertex(VertexConsumer buffer, PoseStack poses, float x, float y, float z,
                               float r, float g, float b, float a) {
        buffer.vertex(poses.last().pose(), x, y, z).color(r, g, b, a).endVertex();
    }
}

final class RenderChopperMine extends EntityRenderer<EntityChopperMine> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/models/chopperbomb.png");
    private final ChopperMineModel model;

    RenderChopperMine(EntityRendererProvider.Context context) {
        super(context);
        this.model = new ChopperMineModel(context.bakeLayer(Mob2Client.CHOPPER_MINE_LAYER));
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(EntityChopperMine entity) {
        return TEXTURE;
    }

    @Override
    public void render(EntityChopperMine mine, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        poses.scale(1.5F, 1.5F, 1.5F);
        poses.mulPose(Axis.XP.rotationDegrees(180.0F));
        this.model.renderToBuffer(poses, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                light, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        poses.popPose();
        super.render(mine, yaw, partial, poses, buffers, light);
    }
}

abstract class RenderVehicle<T extends Entity> extends EntityRenderer<T> {
    private final ResourceLocation texture;
    private final String modelPath;
    private Mob2ObjMesh mesh;

    RenderVehicle(EntityRendererProvider.Context context, String texturePath, String modelPath) {
        super(context);
        this.texture = new ResourceLocation(HbmPort.MOD_ID, texturePath);
        this.modelPath = modelPath;
        this.shadowRadius = 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return this.texture;
    }

    protected abstract void configure(T entity, PoseStack poses, float partial);

    @Override
    public void render(T entity, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        this.configure(entity, poses, partial);
        if (this.mesh == null) this.mesh = Mob2ObjMesh.load(this.modelPath);
        this.mesh.drawAll(poses.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(this.texture)),
                light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poses.popPose();
        super.render(entity, yaw, partial, poses, buffers, light);
    }
}

final class RenderBoxcar extends RenderVehicle<EntityBoxcar> {
    RenderBoxcar(EntityRendererProvider.Context context) {
        super(context, "textures/models/boxcar.png", "models/boxcar.obj");
    }

    @Override
    protected void configure(EntityBoxcar entity, PoseStack poses, float partial) {
        poses.translate(0.0F, 0.0F, -1.5F);
        poses.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poses.mulPose(Axis.XP.rotationDegrees(90.0F));
    }
}

final class RenderDuchessGambit extends RenderVehicle<EntityDuchessGambit> {
    RenderDuchessGambit(EntityRendererProvider.Context context) {
        super(context, "textures/models/duchessgambit.png", "models/duchessgambit.obj");
    }

    @Override
    protected void configure(EntityDuchessGambit entity, PoseStack poses, float partial) {
        poses.translate(0.0F, 0.0F, -1.0F);
    }
}

final class RenderTorpedo extends RenderVehicle<EntityTorpedo> {
    RenderTorpedo(EntityRendererProvider.Context context) {
        super(context, "textures/models/weapons/torpedo.png", "models/weapons/torpedo.obj");
    }

    @Override
    protected void configure(EntityTorpedo entity, PoseStack poses, float partial) {
        float f = entity.tickCount + partial;
        poses.mulPose(Axis.XP.rotationDegrees(Math.min(85.0F, f * 3.0F)));
    }
}

/**
 * {@code RenderBomber}: the Dornier (styles 0-4) and the B-29 (styles 5-8) of the airstrike designator, with the
 * original wobble, scale and orientation.
 */
final class RenderBomber extends EntityRenderer<EntityBomber> {
    private static final ResourceLocation[] TEXTURES = {
            tex("dornier_1"), tex("dornier_1"), tex("dornier_2"), tex("dornier_1"), tex("dornier_4"),
            tex("b29_0"), tex("b29_1"), tex("b29_2"), tex("b29_3")};
    private Mob2ObjMesh dornier;
    private Mob2ObjMesh b29;

    RenderBomber(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HbmPort.MOD_ID, "textures/models/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(EntityBomber entity) {
        int style = entity.getStyle();
        return TEXTURES[style >= 0 && style < TEXTURES.length ? style : 0];
    }

    @Override
    public boolean shouldRender(EntityBomber entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return true;
    }

    @Override
    public void render(EntityBomber entity, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        poses.pushPose();
        float yRot = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        float xRot = Mth.rotLerp(partial, entity.xRotO, entity.getXRot());
        poses.mulPose(Axis.YP.rotationDegrees(yRot - 90.0F));
        poses.mulPose(Axis.ZP.rotationDegrees(90.0F));
        poses.mulPose(Axis.ZP.rotationDegrees(xRot));
        poses.mulPose(Axis.XP.rotationDegrees((float) Math.sin((entity.tickCount + partial) * 0.05D) * 10.0F));

        boolean big = entity.getStyle() >= 5;
        if (big) {
            float scale = 30.0F / 3.1F;
            poses.scale(scale, scale, scale);
            poses.mulPose(Axis.YP.rotationDegrees(180.0F));
            if (this.b29 == null) this.b29 = Mob2ObjMesh.load("models/b29.obj");
        } else {
            poses.scale(5.0F, 5.0F, 5.0F);
            poses.mulPose(Axis.YP.rotationDegrees(-90.0F));
            if (this.dornier == null) this.dornier = Mob2ObjMesh.load("models/dornier.obj");
        }
        // The 1.7.10 renderer ignored the texture alpha; the atlas has transparent texels that hold real colour.
        Mob2ObjMesh mesh = big ? this.b29 : this.dornier;
        mesh.drawAll(poses.last(), buffers.getBuffer(RenderType.entitySolid(this.getTextureLocation(entity))),
                light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        poses.popPose();
        super.render(entity, yaw, partial, poses, buffers, light);
    }
}
