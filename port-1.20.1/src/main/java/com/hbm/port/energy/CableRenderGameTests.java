package com.hbm.port.energy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The red cable's connected geometry and multipart assets, ported from {@code Library.canConnect}. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CableRenderGameTests {
    private static final double EPSILON = 1.0E-6D;
    private static final double CORE = 10.5D / 16D;
    private static final String[] SIDES = {"north", "east", "south", "west", "up", "down"};

    @GameTest(template = "empty")
    public static void cableArmsFollowEnergyNeighbours(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        level.setBlockAndUpdate(pos, EnergyRegistration.RED_CABLE.get().defaultBlockState());
        BlockState state = level.getBlockState(pos);
        for (Direction direction : Direction.values()) {
            if (state.getValue(CableBlock.PROPERTY_BY_DIRECTION.get(direction))) {
                helper.fail("An isolated cable must not have an arm to " + direction); return;
            }
        }
        if (Math.abs(CableBlock.getConnectedShape(state).bounds().maxX - CORE) > EPSILON) {
            helper.fail("An isolated cable must use the core cube"); return;
        }

        level.setBlockAndUpdate(pos.east(), EnergyRegistration.POWER_TEST_RECEIVER.get().defaultBlockState());
        state = level.getBlockState(pos);
        if (!state.getValue(CableBlock.EAST)) {
            helper.fail("The cable did not connect to an energy receiver"); return;
        }
        VoxelShape shape = CableBlock.getConnectedShape(state);
        if (Math.abs(shape.bounds().maxX - 1D) > EPSILON || Math.abs(shape.bounds().maxY - CORE) > EPSILON) {
            helper.fail("The east arm has wrong bounds: " + shape.bounds()); return;
        }
        VoxelShape collision = state.getCollisionShape(level, pos, CollisionContext.empty());
        // NOT_SAME is the symmetric difference: it is empty exactly when both shapes agree.
        if (Shapes.joinIsNotEmpty(collision, shape, BooleanOp.NOT_SAME)) {
            helper.fail("The collision shape must match the visible arms"); return;
        }

        level.removeBlock(pos.east(), false);
        state = level.getBlockState(pos);
        if (state.getValue(CableBlock.EAST) || Math.abs(CableBlock.getConnectedShape(state).bounds().maxX - CORE) > EPSILON) {
            helper.fail("Removing the receiver did not shrink the cable"); return;
        }

        level.setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
        if (level.getBlockState(pos).getValue(CableBlock.WEST)) {
            helper.fail("A plain stone block must not connect"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cableMultipartAndItemModelExistForEverySide(GameTestHelper helper) {
        JsonObject blockstate = json(helper, "/assets/hbm/blockstates/red_cable.json");
        if (blockstate == null) return;
        JsonArray multipart = blockstate.getAsJsonArray("multipart");
        if (multipart == null || multipart.size() != 7) {
            helper.fail("The red cable blockstate must be a seven-part multipart"); return;
        }
        for (String side : SIDES) {
            boolean arm = false;
            boolean core = false;
            for (JsonElement part : multipart) {
                JsonObject entry = part.getAsJsonObject();
                String model = entry.getAsJsonObject("apply").get("model").getAsString();
                if (model.equals("hbm:block/red_cable")) core = true;
                JsonObject when = entry.getAsJsonObject("when");
                JsonElement value = when == null ? null : when.get(side);
                if (value != null && "true".equals(value.getAsString())
                        && model.equals("hbm:block/red_cable_arm_" + side)) arm = true;
            }
            if (!arm || !core) {
                helper.fail("Missing core or " + side + " arm in the red cable blockstate"); return;
            }
            if (json(helper, "/assets/hbm/models/block/red_cable_arm_" + side + ".json") == null) return;
        }
        JsonObject item = json(helper, "/assets/hbm/models/item/red_cable.json");
        if (item == null || !"hbm:block/red_cable".equals(item.get("parent").getAsString())) {
            helper.fail("The cable item must render the core model"); return;
        }
        helper.succeed();
    }

    private static JsonObject json(GameTestHelper helper, String path) {
        try (InputStream stream = CableRenderGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Missing resource " + path);
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            helper.fail("Could not read " + path + ": " + e.getMessage());
            return null;
        }
    }

    private CableRenderGameTests() { }
}
