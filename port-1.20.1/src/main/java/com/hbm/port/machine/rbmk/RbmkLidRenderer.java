package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The cover panel of an RBMK column. The original swaps the whole column texture (the {@code _cover_*} and
 * {@code _glass_*} icons) for a lidded column; the single block of the port keeps its model and gets the panel
 * painted over its five visible faces, a hair outside the block.
 */
public class RbmkLidRenderer implements BlockEntityRenderer<RbmkColumnEntity> {
    private static final float E = 0.001F;

    public RbmkLidRenderer(BlockEntityRendererProvider.Context context) { }

    /** The original icon name of a block: the fuel channels are called {@code rbmk_element*}. */
    static String textureBase(String blockId) {
        return blockId.startsWith("rbmk_rod") ? "rbmk_element" + blockId.substring("rbmk_rod".length()) : blockId;
    }

    private static ResourceLocation texture(String base, boolean glass, boolean top) {
        return new ResourceLocation(HbmPort.MOD_ID,
                "textures/block/" + base + (glass ? "_glass_" : "_cover_") + (top ? "top" : "side") + ".png");
    }

    @Override
    public void render(RbmkColumnEntity column, float partial, PoseStack poses, MultiBufferSource buffers,
                       int light, int overlay) {
        if (column.lid == RbmkColumnEntity.LID_NONE || column.getLevel() == null) return;
        boolean glass = column.lid == RbmkColumnEntity.LID_GLASS;
        Block block = column.getBlockState().getBlock();
        var key = ForgeRegistries.BLOCKS.getKey(block);
        if (key == null) return;
        String base = textureBase(key.getPath());
        var level = column.getLevel();
        BlockPos pos = column.getBlockPos();

        VertexConsumer topBuffer = buffers.getBuffer(glass ? RenderType.entityTranslucent(texture(base, true, true))
                : RenderType.entityCutoutNoCull(texture(base, false, true)));
        VertexConsumer sideBuffer = buffers.getBuffer(glass ? RenderType.entityTranslucent(texture(base, true, false))
                : RenderType.entityCutoutNoCull(texture(base, false, false)));

        Matrix4f matrix = poses.last().pose();
        Matrix3f normal = poses.last().normal();
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = pos.relative(dir);
            if (!glass && level.getBlockState(neighbour).isSolidRender(level, neighbour)) continue;
            int faceLight = LevelRenderer.getLightColor(level, neighbour);
            face(dir.getAxis() == Direction.Axis.Y ? topBuffer : sideBuffer, matrix, normal, dir, faceLight, overlay);
        }
    }

    private static void face(VertexConsumer buffer, Matrix4f m, Matrix3f n, Direction dir, int light, int overlay) {
        float lo = -E;
        float hi = 1F + E;
        float[][] c = switch (dir) {
            case DOWN -> new float[][]{{lo, lo, hi}, {lo, lo, lo}, {hi, lo, lo}, {hi, lo, hi}};
            case UP -> new float[][]{{lo, hi, lo}, {lo, hi, hi}, {hi, hi, hi}, {hi, hi, lo}};
            case NORTH -> new float[][]{{hi, hi, lo}, {hi, lo, lo}, {lo, lo, lo}, {lo, hi, lo}};
            case SOUTH -> new float[][]{{lo, hi, hi}, {lo, lo, hi}, {hi, lo, hi}, {hi, hi, hi}};
            case WEST -> new float[][]{{lo, hi, lo}, {lo, lo, lo}, {lo, lo, hi}, {lo, hi, hi}};
            default -> new float[][]{{hi, hi, hi}, {hi, lo, hi}, {hi, lo, lo}, {hi, hi, lo}};
        };
        float[][] uv = {{0F, 0F}, {0F, 1F}, {1F, 1F}, {1F, 0F}};
        if (dir.getAxis() == Direction.Axis.Y) uv = new float[][]{{0F, 0F}, {0F, 1F}, {1F, 1F}, {1F, 0F}};
        for (int i = 0; i < 4; i++) {
            buffer.vertex(m, c[i][0], c[i][1], c[i][2]).color(255, 255, 255, 255).uv(uv[i][0], uv[i][1])
                    .overlayCoords(overlay).uv2(light).normal(n, dir.getStepX(), dir.getStepY(), dir.getStepZ()).endVertex();
        }
    }

    /** Registers the renderer on every block entity type that backs a lid-capable column block. */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() { }

        @SubscribeEvent
        @SuppressWarnings("unchecked")
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            Set<BlockEntityType<?>> types = new HashSet<>();
            for (Block block : ForgeRegistries.BLOCKS) {
                if (!(block instanceof RbmkColumnBlock columnBlock)) continue;
                var be = columnBlock.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
                if (be instanceof RbmkColumnEntity column && column.isLidRemovable()) types.add(be.getType());
            }
            for (BlockEntityType<?> type : types) {
                event.registerBlockEntityRenderer((BlockEntityType<RbmkColumnEntity>) type, RbmkLidRenderer::new);
            }
        }
    }
}
