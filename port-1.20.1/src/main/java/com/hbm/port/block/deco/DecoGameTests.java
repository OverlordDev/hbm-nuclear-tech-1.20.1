package com.hbm.port.block.deco;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DecoGameTests {
    private static final Object[][] BLOCKS = {
            {"basalt", DecoRegistration.BASALT, 5.0F, 10.0F},
            {"basalt_smooth", DecoRegistration.BASALT_SMOOTH, 5.0F, 10.0F},
            {"basalt_brick", DecoRegistration.BASALT_BRICK, 5.0F, 10.0F},
            {"basalt_polished", DecoRegistration.BASALT_POLISHED, 5.0F, 10.0F},
            {"basalt_tiles", DecoRegistration.BASALT_TILES, 5.0F, 10.0F},
            {"concrete_smooth", DecoRegistration.CONCRETE_SMOOTH, 15.0F, 140.0F},
            {"concrete", DecoRegistration.CONCRETE, 15.0F, 140.0F},
            {"concrete_pillar", DecoRegistration.CONCRETE_PILLAR, 15.0F, 180.0F},
            {"brick_concrete", DecoRegistration.BRICK_CONCRETE, 15.0F, 160.0F},
            {"brick_concrete_mossy", DecoRegistration.BRICK_CONCRETE_MOSSY, 15.0F, 160.0F},
            {"brick_concrete_cracked", DecoRegistration.BRICK_CONCRETE_CRACKED, 15.0F, 60.0F},
            {"brick_concrete_broken", DecoRegistration.BRICK_CONCRETE_BROKEN, 15.0F, 45.0F},
            {"reinforced_stone", DecoRegistration.REINFORCED_STONE, 15.0F, 100.0F},
    };

    private static final String[] TEXTURES = {
            "basalt", "basalt_top", "basalt_smooth", "basalt_brick", "basalt_polished", "basalt_tiles",
            "concrete", "concrete_tile", "concrete_pillar_top", "concrete_pillar_side",
            "brick_concrete", "brick_concrete_mossy", "brick_concrete_cracked", "brick_concrete_broken",
            "reinforced_stone"
    };

    @GameTest(template = "empty")
    public static void decoBlocksMatchOriginalProperties(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (Object[] entry : BLOCKS) {
            String name = (String) entry[0];
            Block block = (Block) ((RegistryObject<?>) entry[1]).get();
            BlockState state = block.defaultBlockState();
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(new ResourceLocation(HbmPort.MOD_ID, name))) {
                helper.fail("Block " + name + " is registered under the wrong name");
                return;
            }
            if (!(block.asItem() instanceof BlockItem item) || item.getBlock() != block) {
                helper.fail("Block " + name + " has no matching block item");
                return;
            }
            if (state.getDestroySpeed(helper.getLevel(), pos) != (float) entry[2]) {
                helper.fail("Block " + name + " has the wrong hardness");
                return;
            }
            if (block.getExplosionResistance() != (float) entry[3]) {
                helper.fail("Block " + name + " has the wrong blast resistance");
                return;
            }
            if (!state.requiresCorrectToolForDrops()) {
                helper.fail("Block " + name + " does not require its correct tool");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decoPickaxeTagContainsEveryBlock(GameTestHelper helper) {
        for (Object[] entry : BLOCKS) {
            Block block = (Block) ((RegistryObject<?>) entry[1]).get();
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Block " + entry[0] + " is missing from minecraft:mineable/pickaxe");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decoNoSpawnOnlyWhereOriginalDid(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block[] noSpawn = {DecoRegistration.CONCRETE_SMOOTH.get(), DecoRegistration.CONCRETE.get(), DecoRegistration.BRICK_CONCRETE.get()};
        for (Block block : noSpawn) {
            BlockState state = block.defaultBlockState();
            if (state.isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE)
                    || block.isValidSpawn(state, helper.getLevel(), pos, SpawnPlacements.Type.ON_GROUND, EntityType.ZOMBIE)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " must not allow mob spawning");
                return;
            }
        }
        boolean normalSpawn = Blocks.STONE.defaultBlockState().isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE);
        Block[] spawnable = {
                DecoRegistration.BASALT.get(), DecoRegistration.BASALT_SMOOTH.get(), DecoRegistration.BASALT_BRICK.get(),
                DecoRegistration.BASALT_POLISHED.get(), DecoRegistration.BASALT_TILES.get(), DecoRegistration.CONCRETE_PILLAR.get(),
                DecoRegistration.BRICK_CONCRETE_MOSSY.get(), DecoRegistration.BRICK_CONCRETE_CRACKED.get(),
                DecoRegistration.BRICK_CONCRETE_BROKEN.get(), DecoRegistration.REINFORCED_STONE.get()
        };
        for (Block block : spawnable) {
            if (block.defaultBlockState().isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE) != normalSpawn) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " changed the default mob spawning behaviour");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decoPillarsKeepOriginalOrientation(GameTestHelper helper) {
        Block basalt = DecoRegistration.BASALT.get();
        if (basalt instanceof RotatedPillarBlock || basalt.defaultBlockState().hasProperty(RotatedPillarBlock.AXIS)) {
            helper.fail("Basalt must stay the original static BlockPillar without an axis");
            return;
        }
        Block pillar = DecoRegistration.CONCRETE_PILLAR.get();
        if (!(pillar instanceof RotatedPillarBlock)) {
            helper.fail("Concrete pillar must stay a rotatable pillar block");
            return;
        }
        BlockState state = pillar.defaultBlockState();
        if (state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y
                || state.rotate(Rotation.CLOCKWISE_90).getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y
                || state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X).rotate(Rotation.CLOCKWISE_90)
                        .getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
            helper.fail("Concrete pillar does not use the original rotated-pillar axis semantics");
            return;
        }
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        Player player = helper.makeMockPlayer();
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(pillar),
                new BlockHitResult(Vec3.atCenterOf(floor), Direction.NORTH, floor, false));
        BlockState placed = pillar.getStateForPlacement(context);
        if (placed == null || placed.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
            helper.fail("Concrete pillar does not align to the clicked face like the original");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decoPillarModelsUseTopAndSideTextures(GameTestHelper helper) {
        JsonObject basaltModel = readResource(helper, "/assets/hbm/models/block/basalt.json");
        if (basaltModel == null) return;
        if (!"minecraft:block/cube_column".equals(string(basaltModel, "parent"))
                || !"hbm:block/basalt_top".equals(texture(basaltModel, "end"))
                || !"hbm:block/basalt".equals(texture(basaltModel, "side"))) {
            helper.fail("Basalt model does not use basalt_top on the ends and basalt on the sides");
            return;
        }
        JsonObject pillarModel = readResource(helper, "/assets/hbm/models/block/concrete_pillar.json");
        if (pillarModel == null) return;
        if (!"minecraft:block/cube_column".equals(string(pillarModel, "parent"))
                || !"hbm:block/concrete_pillar_top".equals(texture(pillarModel, "end"))
                || !"hbm:block/concrete_pillar_side".equals(texture(pillarModel, "side"))) {
            helper.fail("Concrete pillar model does not use the top and side textures");
            return;
        }
        JsonObject basaltState = readResource(helper, "/assets/hbm/blockstates/basalt.json");
        if (basaltState == null) return;
        if (!basaltState.getAsJsonObject("variants").has("")) {
            helper.fail("Basalt blockstate must be a single static variant");
            return;
        }
        JsonObject pillarState = readResource(helper, "/assets/hbm/blockstates/concrete_pillar.json");
        if (pillarState == null) return;
        JsonObject variants = pillarState.getAsJsonObject("variants");
        for (String axis : new String[]{"x", "y", "z"}) {
            if (!variants.has("axis=" + axis)) {
                helper.fail("Concrete pillar blockstate is missing axis=" + axis);
                return;
            }
        }
        for (String texture : TEXTURES) {
            if (DecoGameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + texture + ".png") == null) {
                helper.fail("Missing texture hbm:block/" + texture);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decoCraftingRecipesMatchOriginal(GameTestHelper helper) {
        checkShaped(helper, "reinforced_stone", new String[]{"FBF", "BFB", "FBF"},
                Map.of('F', Items.COBBLESTONE, 'B', Items.STONE), DecoRegistration.REINFORCED_STONE.get(), 4);
        checkShaped(helper, "concrete", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.CONCRETE_SMOOTH.get()), DecoRegistration.CONCRETE.get(), 4);
        checkShaped(helper, "concrete_pillar", new String[]{"CBC", "CBC", "CBC"},
                Map.of('C', DecoRegistration.CONCRETE_SMOOTH.get(), 'B', Items.IRON_BARS), DecoRegistration.CONCRETE_PILLAR.get(), 6);
        checkShaped(helper, "brick_concrete_from_smooth", new String[]{" C ", "CBC", " C "},
                Map.of('C', DecoRegistration.CONCRETE_SMOOTH.get(), 'B', Items.CLAY_BALL), DecoRegistration.BRICK_CONCRETE.get(), 4);
        checkShaped(helper, "brick_concrete_from_concrete", new String[]{" C ", "CBC", " C "},
                Map.of('C', DecoRegistration.CONCRETE.get(), 'B', Items.CLAY_BALL), DecoRegistration.BRICK_CONCRETE.get(), 4);
        checkShaped(helper, "brick_concrete_mossy", new String[]{"CCC", "CVC", "CCC"},
                Map.of('C', DecoRegistration.BRICK_CONCRETE.get(), 'V', Items.VINE), DecoRegistration.BRICK_CONCRETE_MOSSY.get(), 8);
        checkShaped(helper, "brick_concrete_cracked", new String[]{" C ", "C C", " C "},
                Map.of('C', DecoRegistration.BRICK_CONCRETE.get()), DecoRegistration.BRICK_CONCRETE_CRACKED.get(), 6);
        checkShaped(helper, "brick_concrete_broken", new String[]{" C ", "C C", " C "},
                Map.of('C', DecoRegistration.BRICK_CONCRETE_CRACKED.get()), DecoRegistration.BRICK_CONCRETE_BROKEN.get(), 6);
        checkShaped(helper, "basalt_polished", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.BASALT_SMOOTH.get()), DecoRegistration.BASALT_POLISHED.get(), 4);
        checkShaped(helper, "basalt_brick", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.BASALT_POLISHED.get()), DecoRegistration.BASALT_BRICK.get(), 4);
        checkShaped(helper, "basalt_tiles", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.BASALT_BRICK.get()), DecoRegistration.BASALT_TILES.get(), 4);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void basaltSmeltsIntoSmoothBasalt(GameTestHelper helper) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "basalt_smooth_from_smelting"))
                .orElseThrow(() -> new IllegalStateException("Missing basalt smelting recipe"));
        if (!(recipe instanceof SmeltingRecipe smelting)) {
            helper.fail("Basalt smelting recipe has the wrong type");
            return;
        }
        ItemStack result = smelting.getResultItem(helper.getLevel().registryAccess());
        if (!result.is(DecoRegistration.BASALT_SMOOTH.get().asItem()) || result.getCount() != 1
                || Math.abs(smelting.getExperience() - 0.1F) > 1.0E-6F || smelting.getCookingTime() != 200
                || !smelting.getIngredients().get(0).test(new ItemStack(DecoRegistration.BASALT.get()))) {
            helper.fail("Basalt smelting recipe does not match the original");
            return;
        }
        helper.succeed();
    }

    private static void checkShaped(GameTestHelper helper, String id, String[] pattern, Map<Character, ? extends ItemLike> keys, Block expected, int count) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int column = 0; column < pattern[row].length(); column++) {
                char key = pattern[row].charAt(column);
                if (key != ' ') grid.setItem(row * 3 + column, new ItemStack(keys.get(key)));
            }
        }
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
        if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + id + " does not match its original pattern");
            return;
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(expected.asItem()) || result.getCount() != count) {
            helper.fail("Recipe " + id + " returned " + result + " instead of " + count + "x " + expected.asItem());
        }
    }

    private static JsonObject readResource(GameTestHelper helper, String path) {
        try (InputStream stream = DecoGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Missing resource " + path);
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            helper.fail("Could not read resource " + path + ": " + exception.getMessage());
            return null;
        }
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) ? object.get(key).getAsString() : "";
    }

    private static String texture(JsonObject model, String key) {
        return model.has("textures") ? string(model.getAsJsonObject("textures"), key) : "";
    }
}
