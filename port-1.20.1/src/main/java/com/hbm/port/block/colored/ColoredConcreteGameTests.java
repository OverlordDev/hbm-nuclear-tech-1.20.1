package com.hbm.port.block.colored;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.deco.NoSpawnBlock;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ColoredConcreteGameTests {
    @GameTest(template = "empty")
    public static void coloredConcreteBlocksMatchOriginalProperties(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (String color : ColoredConcreteRegistration.COLORS) {
            String name = "concrete_colored_" + color;
            Block block = ColoredConcreteRegistration.block(color).get();
            BlockState state = block.defaultBlockState();
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(new ResourceLocation(HbmPort.MOD_ID, name))) {
                helper.fail("Block " + name + " is registered under the wrong name");
                return;
            }
            if (!(block instanceof NoSpawnBlock)) {
                helper.fail("Block " + name + " must use the original no-spawn block behaviour");
                return;
            }
            if (!(block.asItem() instanceof BlockItem item) || item.getBlock() != block) {
                helper.fail("Block " + name + " has no matching block item");
                return;
            }
            if (state.getDestroySpeed(helper.getLevel(), pos) != 15.0F) {
                helper.fail("Block " + name + " has the wrong hardness");
                return;
            }
            if (block.getExplosionResistance() != 140.0F) {
                helper.fail("Block " + name + " has the wrong blast resistance");
                return;
            }
            if (!state.requiresCorrectToolForDrops()) {
                helper.fail("Block " + name + " does not require its correct tool");
                return;
            }
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Block " + name + " is missing from minecraft:mineable/pickaxe");
                return;
            }
            if (state.isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE)
                    || block.isValidSpawn(state, helper.getLevel(), pos, SpawnPlacements.Type.ON_GROUND, EntityType.ZOMBIE)) {
                helper.fail("Block " + name + " must not allow mob spawning");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coloredConcreteDyeRecipesMatchOriginal(GameTestHelper helper) {
        for (int i = 0; i < ColoredConcreteRegistration.COLORS.length; i++) {
            String color = ColoredConcreteRegistration.COLORS[i];
            String id = "concrete_colored_" + color + "_from_smooth";
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id))
                    .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
            if (!(recipe instanceof CraftingRecipe crafting)) {
                helper.fail("Recipe " + id + " has the wrong type");
                return;
            }
            TransientCraftingContainer grid = grid(new String[]{"CCC", "CDC", "CCC"},
                    Map.of('C', (ItemLike) DecoRegistration.CONCRETE_SMOOTH.get(), 'D', (ItemLike) dye(color)));
            if (!crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe " + id + " does not match its original pattern");
                return;
            }
            ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
            if (!result.is(ColoredConcreteRegistration.block(color).get().asItem()) || result.getCount() != 8) {
                helper.fail("Recipe " + id + " returned " + result + " instead of 8x " + color + " concrete");
                return;
            }
            String wrongColor = ColoredConcreteRegistration.COLORS[(i + 1) % ColoredConcreteRegistration.COLORS.length];
            TransientCraftingContainer wrongGrid = grid(new String[]{"CCC", "CDC", "CCC"},
                    Map.of('C', (ItemLike) DecoRegistration.CONCRETE_SMOOTH.get(), 'D', (ItemLike) dye(wrongColor)));
            if (crafting.matches(wrongGrid, helper.getLevel())) {
                helper.fail("Recipe " + id + " also accepted the " + wrongColor + " dye");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coloredConcreteShapelessRecipesReturnSmoothConcrete(GameTestHelper helper) {
        for (String color : ColoredConcreteRegistration.COLORS) {
            String id = "concrete_smooth_from_colored_" + color;
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id))
                    .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
            if (!(recipe instanceof ShapelessRecipe crafting)) {
                helper.fail("Recipe " + id + " is not shapeless");
                return;
            }
            TransientCraftingContainer grid = grid(new String[]{"C"},
                    Map.of('C', (ItemLike) ColoredConcreteRegistration.block(color).get()));
            if (!crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe " + id + " does not match the " + color + " block");
                return;
            }
            ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
            if (!result.is(DecoRegistration.CONCRETE_SMOOTH.get().asItem()) || result.getCount() != 1) {
                helper.fail("Recipe " + id + " returned " + result + " instead of 1x concrete_smooth");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coloredConcreteAssetsMatchOriginal(GameTestHelper helper) {
        for (String color : ColoredConcreteRegistration.COLORS) {
            String name = "concrete_colored_" + color;
            JsonObject state = readResource("/assets/hbm/blockstates/" + name + ".json");
            if (state == null) return;
            JsonObject variants = state.getAsJsonObject("variants");
            if (!variants.has("") || !"hbm:block/".concat(name).equals(string(variants.getAsJsonObject(""), "model"))) {
                helper.fail("Blockstate " + name + " must be a single static variant using its block model");
                return;
            }
            JsonObject blockModel = readResource("/assets/hbm/models/block/" + name + ".json");
            if (blockModel == null) return;
            if (!"minecraft:block/cube_all".equals(string(blockModel, "parent"))
                    || !"hbm:block/concrete_".concat(color).equals(texture(blockModel, "all"))) {
                helper.fail("Block model " + name + " does not use the original concrete_" + color + " texture");
                return;
            }
            JsonObject itemModel = readResource("/assets/hbm/models/item/" + name + ".json");
            if (itemModel == null) return;
            if (!"hbm:block/".concat(name).equals(string(itemModel, "parent"))) {
                helper.fail("Item model " + name + " does not use its block model");
                return;
            }
            JsonObject loot = readResource("/data/hbm/loot_tables/blocks/" + name + ".json");
            if (loot == null) return;
            String lootItem = loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                    .getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString();
            if (!"hbm:".concat(name).equals(lootItem)) {
                helper.fail("Loot table " + name + " does not drop the block itself");
                return;
            }
            if (ColoredConcreteGameTests.class.getResourceAsStream("/assets/hbm/textures/block/concrete_" + color + ".png") == null) {
                helper.fail("Missing texture hbm:block/concrete_" + color);
                return;
            }
        }
        helper.succeed();
    }

    private static Item dye(String color) {
        return switch (color) {
            case "white" -> Items.WHITE_DYE;
            case "orange" -> Items.ORANGE_DYE;
            case "magenta" -> Items.MAGENTA_DYE;
            case "light_blue" -> Items.LIGHT_BLUE_DYE;
            case "yellow" -> Items.YELLOW_DYE;
            case "lime" -> Items.LIME_DYE;
            case "pink" -> Items.PINK_DYE;
            case "gray" -> Items.GRAY_DYE;
            case "silver" -> Items.LIGHT_GRAY_DYE;
            case "cyan" -> Items.CYAN_DYE;
            case "purple" -> Items.PURPLE_DYE;
            case "blue" -> Items.BLUE_DYE;
            case "brown" -> Items.BROWN_DYE;
            case "green" -> Items.GREEN_DYE;
            case "red" -> Items.RED_DYE;
            case "black" -> Items.BLACK_DYE;
            default -> throw new IllegalArgumentException("Unknown colored concrete: " + color);
        };
    }

    private static TransientCraftingContainer grid(String[] pattern, Map<Character, ItemLike> keys) {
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
        return grid;
    }

    private static JsonObject readResource(String path) {
        try (InputStream stream = ColoredConcreteGameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            throw new IllegalStateException("Could not read resource " + path + ": " + exception.getMessage(), exception);
        }
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) ? object.get(key).getAsString() : "";
    }

    private static String texture(JsonObject model, String key) {
        return model.has("textures") ? string(model.getAsJsonObject("textures"), key) : "";
    }
}
