package com.hbm.port.block.pile;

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
public final class PileModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<int[]> CORNERS = new ModelProperty<>();
    private final ConcurrentHashMap<Integer, BakedQuad> fragments = new ConcurrentHashMap<>();
    private final int role;

    private PileModel(BakedModel base, int role) { super(base); this.role = role; }

    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : PileRegistration.PILE.get().getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (id, model) -> new PileModel(model, state.getValue(PileBlock.ROLE)));
        }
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
            boolean h = level.getBlockState(p.relative(x)).is(s.getBlock());
            boolean v = level.getBlockState(p.relative(y)).is(s.getBlock());
            boolean joined = h && v && level.getBlockState(p.relative(x).relative(y)).is(s.getBlock());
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
        boolean end = side.getAxis().isVertical();
        String suffix = end ? (role == 7 ? "_control_top" : "_top") : switch (role) {
            case 1 -> "_core";
            case 3, 5 -> "_input";
            case 4, 6 -> "_output";
            default -> "";
        };
        suffix = type < 4 ? (end || role == 1 ? "_top" : "") : suffix + "_ct";
        ResourceLocation id = new ResourceLocation("hbm", "block/pile_block" + suffix);
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
        int col = type & 1, row = (type >> 1) & 1, unit = type < 4 ? 8 : 4;
        int u = unit * (col + (type / 4 == 2 || type / 4 == 4 ? 2 : 0));
        int v = unit * (row + (type / 4 == 2 || type / 4 == 3 ? 2 : 0));
        var face = new BlockElementFace(side, -1, id.toString(), new BlockFaceUV(new float[]{u, v, u + unit, v + unit}, 0));
        Vector3f min = new Vector3f(4).fma(4, side.step()).fma(4 - 8 * col, left(side).step()).fma(4 - 8 * row, top(side).step());
        return new FaceBakery().bakeQuad(min, new Vector3f(min).add(8, 8, 8), face, sprite, side, BlockModelRotation.X0_Y0, null, true, id);
    }
}
