package com.hbm.port.block.deco4;

import com.hbm.port.HbmPort;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlatemetalModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<int[]> CORNERS = new ModelProperty<>();
    private final ConcurrentHashMap<Integer, BakedQuad> fragments = new ConcurrentHashMap<>();
    private final String color;

    private PlatemetalModel(BakedModel base, String color) { super(base); this.color = color; }

    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        Deco4Registration.PLATES.forEach((color, block) -> event.getModels().computeIfPresent(
                BlockModelShaper.stateToModelLocation(block.get().defaultBlockState()),
                (id, model) -> new PlatemetalModel(model, color)));
    }

    private static boolean connects(BlockState state) {
        return state.getBlock() instanceof Deco4Registration.Platemetal;
    }

    private static Direction top(Direction side) {
        return side == Direction.UP ? Direction.NORTH : side == Direction.DOWN ? Direction.SOUTH : Direction.UP;
    }

    private static Direction left(Direction side) {
        return side.getAxis().isVertical() ? Direction.WEST : side.getClockWise();
    }

    @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos p, BlockState s, ModelData data) {
        int[] corners = new int[24];
        for (Direction side : Direction.values()) for (int i = 0; i < 4; i++) {
            Direction x = (i & 1) == 0 ? left(side) : left(side).getOpposite();
            Direction y = i < 2 ? top(side) : top(side).getOpposite();
            boolean h = connects(level.getBlockState(p.relative(x)));
            boolean v = connects(level.getBlockState(p.relative(y)));
            boolean joined = h && v && connects(level.getBlockState(p.relative(x).relative(y)));
            corners[side.ordinal() * 4 + i] = i + (joined ? 4 : h && v ? 8 : h ? 12 : v ? 16 : 0);
        }
        return data.derive().with(CORNERS, corners).build();
    }

    @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        int[] corners = data.get(CORNERS);
        if (side == null || corners == null) return super.getQuads(state, side, random, data, layer);
        BakedQuad[] result = new BakedQuad[4];
        for (int i = 0; i < 4; i++) {
            int type = corners[side.ordinal() * 4 + i];
            result[i] = fragments.computeIfAbsent(side.ordinal() * 20 + type, key -> fragment(side, type));
        }
        return List.of(result);
    }

    private BakedQuad fragment(Direction side, int type) {
        ResourceLocation id = new ResourceLocation("hbm", "block/platemetal." + color + (type < 4 ? "" : "_ct"));
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
        int col = type & 1, row = (type >> 1) & 1, unit = type < 4 ? 8 : 4;
        int u = unit * (col + (type / 4 == 2 || type / 4 == 4 ? 2 : 0));
        int v = unit * (row + (type / 4 == 2 || type / 4 == 3 ? 2 : 0));
        var face = new BlockElementFace(side, -1, id.toString(), new BlockFaceUV(new float[]{u, v, u + unit, v + unit}, 0));
        Vector3f min = new Vector3f(4).fma(4, side.step()).fma(4 - 8 * col, left(side).step()).fma(4 - 8 * row, top(side).step());
        return new FaceBakery().bakeQuad(min, new Vector3f(min).add(8, 8, 8), face, sprite, side, BlockModelRotation.X0_Y0, null, true, id);
    }
}
