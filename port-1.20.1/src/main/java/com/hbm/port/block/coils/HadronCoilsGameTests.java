package com.hbm.port.block.coils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Contract tests for the nine original {@code BlockHadronCoil} blocks. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HadronCoilsGameTests {
    private static final List<String> ALL = List.of("hadron_coil_alloy", "hadron_coil_gold",
            "hadron_coil_neodymium", "hadron_coil_magtung", "hadron_coil_schrabidium",
            "hadron_coil_schrabidate", "hadron_coil_starmetal", "hadron_coil_chlorophyte",
            "hadron_coil_mese");
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String name) {
        return ForgeRegistries.BLOCKS.getValue(id(name));
    }

    private static Item item(String name) {
        return ForgeRegistries.ITEMS.getValue(id(name));
    }

    @GameTest(template = "empty")
    public static void coilsRegistrationAndItems(GameTestHelper h) {
        h.assertTrue(HadronCoilsRegistration.NAMES.equals(ALL), "original registration order");
        Object[][] fields = {
                {"hadron_coil_alloy", HadronCoilsRegistration.HADRON_COIL_ALLOY.get()},
                {"hadron_coil_gold", HadronCoilsRegistration.HADRON_COIL_GOLD.get()},
                {"hadron_coil_neodymium", HadronCoilsRegistration.HADRON_COIL_NEODYMIUM.get()},
                {"hadron_coil_magtung", HadronCoilsRegistration.HADRON_COIL_MAGTUNG.get()},
                {"hadron_coil_schrabidium", HadronCoilsRegistration.HADRON_COIL_SCHRABIDIUM.get()},
                {"hadron_coil_schrabidate", HadronCoilsRegistration.HADRON_COIL_SCHRABIDATE.get()},
                {"hadron_coil_starmetal", HadronCoilsRegistration.HADRON_COIL_STARMETAL.get()},
                {"hadron_coil_chlorophyte", HadronCoilsRegistration.HADRON_COIL_CHLOROPHYTE.get()},
                {"hadron_coil_mese", HadronCoilsRegistration.HADRON_COIL_MESE.get()},
        };
        for (Object[] row : fields) {
            String name = (String) row[0];
            Block b = block(name);
            h.assertTrue(b != null && b != Blocks.AIR && b == row[1] && b instanceof HadronCoilBlock, name + " block");
            h.assertTrue(id(name).equals(ForgeRegistries.BLOCKS.getKey(b)), name + " block id");
            h.assertTrue(item(name) instanceof BlockItem blockItem && blockItem.getBlock() == b
                    && b.asItem() == blockItem, name + " item");
            h.assertTrue(id(name).equals(ForgeRegistries.ITEMS.getKey(item(name))), name + " item id");
            h.assertTrue(new ItemStack(b).getRarity() == Rarity.COMMON, name + " rarity");
            BlockState state = b.defaultBlockState();
            h.assertTrue(!state.hasBlockEntity() && b.getStateDefinition().getPossibleStates().size() == 1,
                    name + " stateless");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coilsExactValues(GameTestHelper h) {
        BlockPos abs = h.absolutePos(POS);
        for (String name : ALL) {
            Block b = block(name);
            BlockState s = b.defaultBlockState();
            h.assertTrue(s.getDestroySpeed(h.getLevel(), abs) == 5.0F, name + " hardness");
            h.assertTrue(b.getExplosionResistance() == 10.0F, name + " resistance");
            h.assertTrue(s.getSoundType() == SoundType.METAL, name + " sound");
            h.assertTrue(s.getLightEmission() == 0, name + " light");
            h.assertTrue(s.requiresCorrectToolForDrops(), name + " tool");
            h.assertTrue(b.getRenderShape(s) == RenderShape.MODEL, name + " render shape");
            h.assertTrue(!s.isRandomlyTicking() && s.getFluidState().isEmpty() && !s.isSignalSource(),
                    name + " passive");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coilsFullCubeOcclusionAndPlacement(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Player player = h.makeMockPlayer();
        AABB cube = new AABB(0, 0, 0, 1, 1, 1);
        for (String name : ALL) {
            Block b = block(name);
            BlockState s = b.defaultBlockState();
            h.assertTrue(s.canOcclude() && s.isCollisionShapeFullBlock(level, abs), name + " occlude");
            h.assertTrue(s.getShape(level, abs).bounds().equals(cube)
                    && s.getCollisionShape(level, abs).bounds().equals(cube)
                    && s.getOcclusionShape(level, abs).bounds().equals(cube), name + " full cube shapes");
            h.assertTrue(s.isSolidRender(level, abs) && s.getLightBlock(level, abs) == 15, name + " solid");
            for (Direction face : Direction.values()) {
                BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                        new ItemStack(b), new BlockHitResult(Vec3.atCenterOf(abs), face, abs, false));
                h.assertTrue(b.getStateForPlacement(context).equals(s), name + " placement " + face);
            }
            h.setBlock(POS, b);
            h.assertBlockPresent(b, POS);
            h.assertTrue(h.getBlockState(POS).equals(s), name + " placed state");
            h.setBlock(POS, Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coilsHarvestAndSelfDrops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        for (String name : ALL) {
            Block b = block(name);
            h.setBlock(POS, b);
            BlockState s = b.defaultBlockState();
            Player player = h.makeMockPlayer();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.assertTrue(!s.canHarvestBlock(level, abs, player), name + " bare hand");
            ItemStack tool = new ItemStack(Items.WOODEN_PICKAXE);
            player.setItemInHand(InteractionHand.MAIN_HAND, tool);
            h.assertTrue(s.canHarvestBlock(level, abs, player), name + " pickaxe");
            List<ItemStack> drops = Block.getDrops(s, level, abs, null, player, tool);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()) && drops.get(0).getCount() == 1,
                    name + " drops " + drops);
            h.assertTrue(b.getLootTable().equals(id("blocks/" + name)), name + " loot table id");
            LootTable table = level.getServer().getLootData().getLootTable(b.getLootTable());
            h.assertTrue(table != LootTable.EMPTY, name + " loot table loaded");
            h.setBlock(POS, Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coilsConnectOnlyToCoils(GameTestHelper h) {
        LevelReader level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        for (String name : ALL) {
            HadronCoilBlock coil = (HadronCoilBlock) block(name);
            for (String other : ALL) {
                Block otherBlock = block(other);
                h.assertTrue(coil.canConnect(level, abs, otherBlock), name + " -> " + other);
                h.assertTrue(coil.canConnect(otherBlock.defaultBlockState()), name + " state -> " + other);
            }
            for (Block notCoil : List.of(Blocks.AIR, Blocks.STONE, Blocks.GLASS, Blocks.IRON_BLOCK, Blocks.CHEST)) {
                h.assertTrue(!coil.canConnect(level, abs, notCoil), name + " -> " + notCoil);
                h.assertTrue(!coil.canConnect(notCoil.defaultBlockState()), name + " state -> " + notCoil);
            }
        }
        h.succeed();
    }

    private static void checkUncraft(GameTestHelper h, String path, String input, String output, int count) {
        var level = h.getLevel();
        Recipe<?> raw = level.getRecipeManager().byKey(id("coils1/" + path)).orElse(null);
        if (!(raw instanceof CraftingRecipe recipe)) {
            h.fail(path + " missing or not a crafting recipe");
            return;
        }
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        grid.setItem(0, new ItemStack(item(input)));
        ItemStack result = recipe.assemble(grid, level.registryAccess());
        h.assertTrue(recipe.matches(grid, level) && recipe.getIngredients().size() == 1, path + " matches");
        h.assertTrue(result.is(item(output)) && result.getCount() == count, path + " result " + result);
        grid.setItem(0, new ItemStack(Items.STICK));
        h.assertTrue(!recipe.matches(grid, level), path + " rejects other input");
    }

    @GameTest(template = "empty")
    public static void coilsUncraftRecipesMatchOriginal(GameTestHelper h) {
        var level = h.getLevel();
        int total = 0;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe.getId().getNamespace().equals(HbmPort.MOD_ID)
                    && recipe.getId().getPath().startsWith("coils1/")) total++;
        }
        h.assertTrue(total == 8, "expected 8 coils1 recipes, got " + total);
        checkUncraft(h, "hadron_coil_gold_uncraft", "hadron_coil_gold", "wire_dense_gold", 4);
        checkUncraft(h, "hadron_coil_chlorophyte_uncraft", "hadron_coil_chlorophyte",
                "powder_chlorophyte", 2);
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            ItemStack result = recipe.getResultItem(level.registryAccess());
            for (String name : ALL) {
                h.assertTrue(!result.is(block(name).asItem()), "unexpected coil output " + recipe.getId());
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coilsPickaxeTag(GameTestHelper h) {
        TagKey<Block> local = TagKey.create(Registries.BLOCK, id("coils1_mineable"));
        for (String name : ALL) {
            BlockState s = block(name).defaultBlockState();
            h.assertTrue(s.is(local), name + " coils1_mineable");
            h.assertTrue(s.is(BlockTags.MINEABLE_WITH_PICKAXE), name + " mineable/pickaxe");
            h.assertTrue(!s.is(BlockTags.NEEDS_STONE_TOOL) && !s.is(BlockTags.NEEDS_IRON_TOOL)
                    && !s.is(BlockTags.NEEDS_DIAMOND_TOOL), name + " tier");
        }
        h.assertTrue(!Blocks.STONE.defaultBlockState().is(local), "coils1_mineable must stay slice-local");
        h.succeed();
    }

    private static JsonObject readResource(String path) {
        try (InputStream stream = HadronCoilsGameTests.class.getResourceAsStream(path)) {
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

    @GameTest(template = "empty")
    public static void coilsAssetsMatchOriginal(GameTestHelper h) {
        for (String name : ALL) {
            JsonObject state = readResource("/assets/hbm/blockstates/" + name + ".json");
            JsonObject variants = state.getAsJsonObject("variants");
            h.assertTrue(variants.size() == 1 && variants.has("")
                    && ("hbm:block/" + name).equals(string(variants.getAsJsonObject(""), "model")),
                    name + " blockstate");
            JsonObject blockModel = readResource("/assets/hbm/models/block/" + name + ".json");
            h.assertTrue("minecraft:block/cube_all".equals(string(blockModel, "parent"))
                    && ("hbm:block/" + name).equals(texture(blockModel, "all")), name + " block model");
            JsonObject itemModel = readResource("/assets/hbm/models/item/" + name + ".json");
            h.assertTrue(("hbm:block/" + name).equals(string(itemModel, "parent")), name + " item model");
            JsonObject loot = readResource("/data/hbm/loot_tables/blocks/" + name + ".json");
            String lootItem = loot.getAsJsonArray("pools").get(0).getAsJsonObject()
                    .getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString();
            h.assertTrue(("hbm:" + name).equals(lootItem), name + " loot table");
            h.assertTrue(HadronCoilsGameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + name + ".png") != null
                    && HadronCoilsGameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + name + "_ct.png") != null,
                    name + " textures");
        }
        h.succeed();
    }
}
