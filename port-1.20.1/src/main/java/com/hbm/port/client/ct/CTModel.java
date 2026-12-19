package com.hbm.port.client.ct;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

/**
 * Neighbour-aware baked model for {@code deco_steel}/{@code deco_rusty_steel}: the port of the
 * {@code RenderBlocksCT} face assembly. Each face is four 8x8 quadrant quads whose UVs come from
 * the base 16 px texture (family {@code F}) or the 32 px {@code _ct} texture (the other families),
 * selected by {@link SteelCT} from the eight neighbours in the face plane.
 *
 * <p>1.20.1 gives {@code getQuads} no level or position, so {@link #getModelData} resolves the
 * neighbours once per block and stores the 24 fragment ids in a model data property. Without that
 * data (item rendering) the model falls back to the plain base cube.</p>
 */
public final class CTModel implements BakedModel {
    public static final ModelProperty<int[]> FRAGMENTS = new ModelProperty<>();

    private final TextureAtlasSprite base;
    private final TextureAtlasSprite connected;
    /** For each face, the eight lexical neighbour offsets (TL, TC, TR, CL, CR, BL, BC, BR). */
    private static final int[][][] ACCESS = new int[6][8][3];

    static {
        ACCESS[Direction.DOWN.ordinal()] = lexical(Direction.SOUTH, Direction.WEST);
        ACCESS[Direction.UP.ordinal()] = lexical(Direction.NORTH, Direction.WEST);
        ACCESS[Direction.NORTH.ordinal()] = lexical(Direction.UP, Direction.EAST);
        ACCESS[Direction.SOUTH.ordinal()] = lexical(Direction.UP, Direction.WEST);
        ACCESS[Direction.WEST.ordinal()] = lexical(Direction.UP, Direction.NORTH);
        ACCESS[Direction.EAST.ordinal()] = lexical(Direction.UP, Direction.SOUTH);
    }

    private static int[][] lexical(Direction up, Direction left) {
        Direction down = up.getOpposite();
        Direction right = left.getOpposite();
        return new int[][]{
                offset(up, left), offset(up), offset(up, right),
                offset(left), offset(right),
                offset(down, left), offset(down), offset(down, right)};
    }

    private static int[] offset(Direction... directions) {
        int x = 0, y = 0, z = 0;
        for (Direction direction : directions) {
            x += direction.getStepX();
            y += direction.getStepY();
            z += direction.getStepZ();
        }
        return new int[]{x, y, z};
    }

    private static Direction right(Direction face) {
        return switch (face) {
            case DOWN, UP -> Direction.EAST;
            case NORTH -> Direction.WEST;
            case SOUTH -> Direction.EAST;
            case WEST -> Direction.SOUTH;
            case EAST -> Direction.NORTH;
        };
    }

    private static Direction down(Direction face) {
        return switch (face) {
            case UP -> Direction.NORTH;
            case DOWN -> Direction.SOUTH;
            default -> Direction.DOWN;
        };
    }

    CTModel(TextureAtlasSprite base, TextureAtlasSprite connected) {
        this.base = base;
        this.connected = connected;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
            ModelData data, RenderType renderType) {
        int[] fragments = data.get(FRAGMENTS);
        List<BakedQuad> quads = new ArrayList<>();
        // Every quad lies on a cube face and is culled by that face, so the unculled list stays empty.
        if (side == null) return quads;
        Direction[] faces = {side};
        for (Direction face : faces) {
            if (fragments == null) {
                quads.add(quad(face, 0, 0, 0, true));
                continue;
            }
            int o = face.ordinal() * 4;
            quads.add(quad(face, fragments[o], 0, 0, false));
            quads.add(quad(face, fragments[o + 1], 1, 0, false));
            quads.add(quad(face, fragments[o + 2], 0, 1, false));
            quads.add(quad(face, fragments[o + 3], 1, 1, false));
        }
        return quads;
    }

    /** Resolves the eight neighbours of every face once per block position. */
    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        int[] fragments = new int[24];
        for (Direction face : Direction.values()) {
            int[] faceFragments = SteelCT.faceFragments(neighbours(level, pos, face));
            System.arraycopy(faceFragments, 0, fragments, face.ordinal() * 4, 4);
        }
        return data.derive().with(FRAGMENTS, fragments).build();
    }

    private static boolean[] neighbours(BlockAndTintGetter level, BlockPos pos, Direction face) {
        boolean[] result = new boolean[8];
        int[][] offsets = ACCESS[face.ordinal()];
        for (int i = 0; i < 8; i++) {
            Block block = level.getBlockState(pos.offset(offsets[i][0], offsets[i][1], offsets[i][2])).getBlock();
            result[i] = isSteel(block);
        }
        return result;
    }

    private static boolean isSteel(Block block) {
        return block == com.hbm.port.block.deco.DecoRegistration.DECO_STEEL.get()
                || block == com.hbm.port.block.deco.DecoRegistration.DECO_RUSTY_STEEL.get();
    }

    /**
     * One quadrant quad. {@code fragment} selects the texture cell through {@link SteelCT},
     * {@code uHalf}/{@code vHalf} pick the quadrant in the original TL/TR/BL/BR order.
     */
    private BakedQuad quad(Direction face, int fragment, int uHalf, int vHalf, boolean full) {
        int family = SteelCT.family(fragment);
        TextureAtlasSprite sprite = family == 0 ? this.base : this.connected;
        int grid = SteelCT.gridSize(fragment);
        int[] cell = SteelCT.cell(fragment);
        float span = 1F / grid;
        float minU = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * (cell[0] * span);
        float maxU = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * ((cell[0] + 1) * span);
        float minV = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * (cell[1] * span);
        float maxV = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * ((cell[1] + 1) * span);

        float u0 = full ? 0F : uHalf * 0.5F;
        float u1 = full ? 1F : u0 + 0.5F;
        float v0 = full ? 0F : vHalf * 0.5F;
        float v1 = full ? 1F : v0 + 0.5F;

        Direction right = right(face);
        Direction down = down(face);
        float[][] corners = {
                corner(face, right, down, u0, v0),
                corner(face, right, down, u0, v1),
                corner(face, right, down, u1, v1),
                corner(face, right, down, u1, v0)};
        float[][] uvs = {{minU, minV}, {minU, maxV}, {maxU, maxV}, {maxU, minV}};

        // Quads must wind counter-clockwise seen from outside, otherwise back-face culling hides them.
        float ax = corners[1][0] - corners[0][0], ay = corners[1][1] - corners[0][1], az = corners[1][2] - corners[0][2];
        float bx = corners[2][0] - corners[1][0], by = corners[2][1] - corners[1][1], bz = corners[2][2] - corners[1][2];
        float dot = (ay * bz - az * by) * face.getStepX() + (az * bx - ax * bz) * face.getStepY()
                + (ax * by - ay * bx) * face.getStepZ();
        if (dot < 0F) {
            float[] c = corners[1]; corners[1] = corners[3]; corners[3] = c;
            float[] t = uvs[1]; uvs[1] = uvs[3]; uvs[3] = t;
        }

        int normal = ((int) (face.getStepX() * 127) & 0xFF) | (((int) (face.getStepY() * 127) & 0xFF) << 8)
                | (((int) (face.getStepZ() * 127) & 0xFF) << 16);
        // BLOCK vertex format: position(3) colour(1) uv(2) light(1) normal(1) = 8 ints per vertex.
        int[] vertexData = new int[4 * 8];
        for (int i = 0; i < 4; i++) {
            int o = i * 8;
            vertexData[o] = Float.floatToRawIntBits(corners[i][0]);
            vertexData[o + 1] = Float.floatToRawIntBits(corners[i][1]);
            vertexData[o + 2] = Float.floatToRawIntBits(corners[i][2]);
            vertexData[o + 3] = -1;
            vertexData[o + 4] = Float.floatToRawIntBits(uvs[i][0]);
            vertexData[o + 5] = Float.floatToRawIntBits(uvs[i][1]);
            vertexData[o + 6] = 0;
            vertexData[o + 7] = normal;
        }
        return new BakedQuad(vertexData, -1, face, sprite, true, true);
    }

    private static float[] corner(Direction face, Direction right, Direction down, float u, float v) {
        float x = 0.5F + face.getStepX() * 0.5F + right.getStepX() * (u - 0.5F) + down.getStepX() * (v - 0.5F);
        float y = 0.5F + face.getStepY() * 0.5F + right.getStepY() * (u - 0.5F) + down.getStepY() * (v - 0.5F);
        float z = 0.5F + face.getStepZ() * 0.5F + right.getStepZ() * (u - 0.5F) + down.getStepZ() * (v - 0.5F);
        return new float[]{x, y, z};
    }

    @Override public boolean useAmbientOcclusion() { return true; }
    @Override public boolean isGui3d() { return true; }
    @Override public boolean usesBlockLight() { return true; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public TextureAtlasSprite getParticleIcon() { return this.base; }
    @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
}
