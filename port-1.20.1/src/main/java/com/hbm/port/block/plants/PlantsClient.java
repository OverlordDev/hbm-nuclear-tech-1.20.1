package com.hbm.port.block.plants;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlantsClient {
    private static final ResourceLocation MID = new ResourceLocation("hbm", "block/plant_reeds_mid");
    private static final ResourceLocation BOTTOM = new ResourceLocation("hbm", "block/plant_reeds_bottom");

    private static Block[] tinted() {
        return new Block[]{PlantsRegistration.block("plant_flower_tobacco"), PlantsRegistration.block("plant_flower_weed"),
                PlantsRegistration.block("plant_tall")};
    }

    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (level == null || pos == null) return GrassColor.get(0.5D, 1D);
            int r = 0, g = 0, b = 0;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                int rgb = level instanceof LevelReader reader
                        ? reader.getBiome(p).value().getFoliageColor()
                        : level.getBlockTint(p, net.minecraft.client.renderer.BiomeColors.FOLIAGE_COLOR_RESOLVER);
                r += rgb >> 16 & 255;
                g += rgb >> 8 & 255;
                b += rgb & 255;
            }
            return r / 9 << 16 | g / 9 << 8 | b / 9;
        }, tinted());
        event.register((state, level, pos, tint) -> 0xBFBFBF, PlantsRegistration.block("plant_reeds"));
    }

    @SubscribeEvent public static void items(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> GrassColor.get(0.5D, 1D), tinted());
    }

    @SubscribeEvent public static void register(ModelEvent.RegisterAdditional event) {
        event.register(MID);
        event.register(BOTTOM);
    }

    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var id = BlockModelShaper.stateToModelLocation(PlantsRegistration.block("plant_reeds").defaultBlockState());
        models.put(id, new Reeds(models.get(id), models.get(MID), models.get(BOTTOM)));
    }

    private static final class Reeds extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<Integer> DEPTH = new ModelProperty<>();
        private final BakedModel middle;
        private final BakedModel bottom;

        Reeds(BakedModel top, BakedModel middle, BakedModel bottom) {
            super(top);
            this.middle = middle;
            this.bottom = bottom;
        }

        @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            int depth = 0;
            for (int y = pos.getY() - 1; y > 0; y--) {
                depth = pos.getY() - y;
                if (!level.getBlockState(pos.atY(y)).is(Blocks.WATER)) break;
            }
            return data.derive().with(DEPTH, depth).build();
        }

        @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
            List<BakedQuad> top = super.getQuads(state, side, random, data, layer);
            Integer depth = data.get(DEPTH);
            if (side != null || depth == null || depth < 2) return top;
            List<BakedQuad> quads = new ArrayList<>(top);
            for (int i = 1; i < depth; i++) {
                BakedModel part = i == depth - 1 ? bottom : middle;
                for (BakedQuad q : part.getQuads(state, null, random, data, layer)) {
                    int[] vertices = q.getVertices().clone();
                    for (int y = 1; y < vertices.length; y += vertices.length / 4) {
                        vertices[y] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[y]) - i);
                    }
                    quads.add(new BakedQuad(vertices, q.getTintIndex(), q.getDirection(), q.getSprite(), q.isShade()));
                }
            }
            return quads;
        }
    }
}
