package com.hbm.port.block.wands;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.radio.LogicBlock;
import com.hbm.port.block.radio.LogicBlockActions;
import com.hbm.port.block.radio.LogicBlockConditions;
import com.hbm.port.block.radio.LogicBlockInteractions;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class WandsGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static void clear(GameTestHelper h, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) {
            h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
    }

    private static void values(GameTestHelper h, String name, float hardness, float resistance, int light,
            boolean requiresTool, boolean hasBe) {
        Block b = block(name);
        h.assertTrue(b != null && b != Blocks.AIR && b.asItem() == item(name), name + " registration");
        BlockState s = b.defaultBlockState();
        h.assertTrue(s.getDestroySpeed(h.getLevel(), POS) == hardness && b.getExplosionResistance() == resistance,
                name + " strength " + s.getDestroySpeed(h.getLevel(), POS) + "/" + b.getExplosionResistance());
        h.assertTrue(s.getSoundType() == SoundType.STONE && s.getLightEmission() == light, name + " sound/light");
        h.assertTrue(s.requiresCorrectToolForDrops() == requiresTool, name + " tool");
        h.assertTrue(s.hasBlockEntity() == hasBe, name + " block entity");
    }

    private static List<ItemStack> drops(GameTestHelper h, Block b) {
        LootTable table = h.getLevel().getServer().getLootData().getLootTable(b.getLootTable());
        LootParams params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.DIAMOND_PICKAXE))
                .withParameter(LootContextParams.BLOCK_STATE, b.defaultBlockState())
                .create(LootContextParamSets.BLOCK);
        return table.getRandomItems(params);
    }

    private static InteractionResult useOn(GameTestHelper h, Player p, ItemStack stack, BlockPos absPos, Direction face, boolean sneak) {
        p.setShiftKeyDown(sneak);
        UseOnContext ctx = new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(absPos), face, absPos, false));
        InteractionResult result = stack.getItem().useOn(ctx);
        p.setShiftKeyDown(false);
        return result;
    }

    private static InteractionResult useBlock(GameTestHelper h, Player p, ItemStack held, BlockPos absPos, Direction face, boolean sneak) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.setShiftKeyDown(sneak);
        InteractionResult result = h.getLevel().getBlockState(absPos).use(h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absPos), face, absPos, false));
        p.setShiftKeyDown(false);
        return result;
    }

    @GameTest(template = "empty", batch = "wands")
    public static void wandsRegistrationAndValues(GameTestHelper h) {
        values(h, "book_guide", 5.0F, 10.0F, 0, true, false);
        values(h, "wand_air", 5.0F, 10.0F, 0, false, false);
        for (String wand : new String[]{"wand_jigsaw", "wand_logic", "wand_loot", "wand_structure", "wand_tandem"}) {
            values(h, wand, -1.0F, 10.0F, 0, true, true);
        }
        values(h, "floodlight", 5.0F, 10.0F, 0, true, true);
        values(h, "floodlight_beam", -1.0F, 1_000_000.0F, 15, false, true);
        values(h, "spotlight_beam", -1.0F, 1_000_000.0F, 15, false, true);
        for (String beam : new String[]{"floodlight_beam", "spotlight_beam"}) {
            Block b = block(beam);
            BlockState s = b.defaultBlockState();
            h.assertTrue(s.isAir() && s.canBeReplaced() && s.getRenderShape() == RenderShape.INVISIBLE, beam + " air");
            h.assertTrue(s.getCollisionShape(h.getLevel(), POS).isEmpty() && s.getShape(h.getLevel(), POS).isEmpty(), beam + " shape");
        }
        h.assertTrue(item("guide_book").getMaxStackSize() == 1 && new ItemStack(item("guide_book")).getMaxStackSize() == 1, "guide stack");
        h.assertTrue(item("wand_k").getMaxStackSize() == 1 && item("wand_s").getMaxStackSize() == 1, "wand stacks");
        for (String name : new String[]{"book_guide", "wand_air", "wand_jigsaw", "wand_logic", "wand_loot", "wand_structure", "wand_tandem", "floodlight", "floodlight_beam", "spotlight_beam"}) {
            h.assertTrue(item(name).getMaxStackSize() == 64, name + " item stack");
        }
        for (String dropped : new String[]{"book_guide", "floodlight"}) {
            List<ItemStack> loot = drops(h, block(dropped));
            h.assertTrue(loot.size() == 1 && loot.get(0).is(item(dropped)) && loot.get(0).getCount() == 1, dropped + " drop");
        }
        for (String empty : new String[]{"wand_air", "wand_jigsaw", "wand_logic", "wand_loot", "wand_structure", "wand_tandem", "floodlight_beam", "spotlight_beam"}) {
            h.assertTrue(drops(h, block(empty)).isEmpty(), empty + " should drop nothing");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void guidePlacementAndWiki(GameTestHelper h) {
        GuideBlock guide = (GuideBlock) block("book_guide");
        Player p = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(POS);
        String[] yaws = {"0", "90", "180", "270"};
        float[] yawValues = {0F, 90F, 180F, 270F};
        Direction[] expected = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < 4; i++) {
            p.setYRot(yawValues[i]);
            BlockPlaceContext ctx = new BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(guide),
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            h.assertTrue(guide.getStateForPlacement(ctx).getValue(GuideBlock.FACING) == expected[i], "yaw " + yaws[i]);
        }
        BlockState state = guide.defaultBlockState().setValue(GuideBlock.FACING, Direction.NORTH);
        h.assertTrue(guide.rotate(state, Rotation.CLOCKWISE_90).getValue(GuideBlock.FACING) == Direction.EAST, "rotate");
        h.assertTrue("https://nucleartech.wiki/wiki/Main_Page".equals(GuideBlock.WIKI_URL), "wiki url");
        h.assertTrue(guide.use(state, h.getLevel(), abs, p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)) == InteractionResult.PASS, "server use");
        p.setShiftKeyDown(true);
        h.assertTrue(guide.use(state, h.getLevel(), abs, p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)) == InteractionResult.PASS, "sneak use");
        p.setShiftKeyDown(false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void guideBookPagesTooltipAndRecipes(GameTestHelper h) {
        GuideBookItem book = (GuideBookItem) item("guide_book");
        h.assertTrue(GuideBookItem.BookType.TEST.pages.size() == 7, "test pages");
        h.assertTrue(GuideBookItem.BookType.RBMK.pages.size() == 16, "rbmk pages");
        h.assertTrue(GuideBookItem.BookType.HADRON.pages.size() == 9, "hadron pages");
        h.assertTrue(GuideBookItem.BookType.STARTER.pages.size() == 18, "starter pages");
        h.assertTrue(GuideBookItem.BookType.TEST.titleScale == 2F && GuideBookItem.BookType.RBMK.titleScale == 1.5F, "scales");
        h.assertTrue(GuideBookItem.BookType.getType(1) == GuideBookItem.BookType.RBMK && GuideBookItem.BookType.getType(2) == GuideBookItem.BookType.HADRON
                && GuideBookItem.BookType.getType(3) == GuideBookItem.BookType.STARTER && GuideBookItem.BookType.getType(5) == GuideBookItem.BookType.RBMK
                && GuideBookItem.BookType.getType(-1) == GuideBookItem.BookType.RBMK && GuideBookItem.BookType.getType(-3) == GuideBookItem.BookType.STARTER, "book type mapping");
        GuideBookItem.GuidePage page12 = GuideBookItem.BookType.STARTER.pages.get(11);
        h.assertTrue("book.starter.title12".equals(page12.title) && page12.titleColor == 0xfece00, "starter page 12");
        GuideBookItem.GuidePage page14 = GuideBookItem.BookType.RBMK.pages.get(13);
        h.assertTrue(page14.title == null && page14.images.size() == 1 && page14.images.get(0).x == -1
                && page14.images.get(0).y == 70 && page14.images.get(0).sizeX == 103 && page14.images.get(0).sizeY == 78
                && page14.images.get(0).image.getPath().equals("textures/gui/book/rbmk13.png"), "rbmk page 14");
        List<ItemStack> creative = GuideBookItem.creativeStacks();
        h.assertTrue(creative.size() == 2 && GuideBookItem.getType(creative.get(0)) == 1
                && GuideBookItem.getType(creative.get(1)) == 3, "creative books");
        ItemStack rbmk = GuideBookItem.stack(GuideBookItem.BookType.RBMK);
        h.assertTrue(rbmk.getMaxStackSize() == 1 && rbmk.getTag().getInt("BookType") == 1, "book stack");
        List<Component> tooltip = rbmk.getTooltipLines(h.makeMockPlayer(), TooltipFlag.NORMAL);
        h.assertTrue(tooltip.size() >= 2, "tooltip");
        BlockPlaceContext ctx = new BlockPlaceContext(h.getLevel(), h.makeMockPlayer(), InteractionHand.MAIN_HAND, rbmk,
                new BlockHitResult(Vec3.atCenterOf(h.absolutePos(POS)), Direction.UP, h.absolutePos(POS), false));
        h.assertTrue(ctx.getItemInHand().getItem() == book, "book item");
        recipe(h, "book_guide", "book_guide", 1, -1, "forge:dyes/black", "minecraft:book", "forge:dyes/black",
                "forge:dyes/blue", "minecraft:book", "forge:dyes/blue", "forge:dyes/black", "minecraft:book", "forge:dyes/black");
        recipe(h, "floodlight", "floodlight", 2, -1, "circuit_capacitor", "plate_steel", "circuit_capacitor",
                "coil_tungsten", "plate_steel", "coil_tungsten", "forge:glass_panes", "", "forge:glass_panes");
        recipe(h, "guide_book_rbmk", "guide_book", 1, 1, "minecraft:book", "minecraft:potato");
        recipe(h, "guide_book_starter", "guide_book", 1, 3, "minecraft:book", "minecraft:iron_ingot");
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String name, String resultItem, int count, int bookType, String... inputs) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        ItemStack result = recipe.getResultItem(h.getLevel().registryAccess());
        h.assertTrue(result.is(item(resultItem)) && result.getCount() == count, name + " result " + result);
        if (bookType >= 0) h.assertTrue(result.hasTag() && result.getTag().getInt("BookType") == bookType, name + " nbt");
        h.assertTrue(recipe.getIngredients().size() == inputs.length, name + " size " + recipe.getIngredients().size());
        for (int i = 0; i < inputs.length; i++) {
            String input = inputs[i];
            ItemStack stack = input.isEmpty() ? ItemStack.EMPTY
                    : input.equals("forge:dyes/black") ? new ItemStack(Items.BLACK_DYE)
                    : input.equals("forge:dyes/blue") ? new ItemStack(Items.BLUE_DYE)
                    : input.equals("forge:glass_panes") ? new ItemStack(Items.GLASS_PANE)
                    : input.contains(":") ? new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(input)))
                    : new ItemStack(item(input));
            h.assertTrue(recipe.getIngredients().get(i).test(stack), name + " slot " + i + " " + input);
        }
    }

    @GameTest(template = "empty", batch = "wands")
    public static void wandsAssetsAndLang(GameTestHelper h) throws IOException {
        for (String block : new String[]{"book_guide", "wand_air", "wand_jigsaw", "wand_logic", "wand_loot", "wand_structure", "wand_tandem", "floodlight", "floodlight_beam", "spotlight_beam"}) {
            h.assertTrue(resource("/assets/hbm/blockstates/" + block + ".json") != null, block + " blockstate");
            h.assertTrue(resource("/assets/hbm/models/item/" + block + ".json") != null, block + " item model");
            h.assertTrue(resource("/data/hbm/loot_tables/blocks/" + block + ".json") != null, block + " loot table");
        }
        h.assertTrue(resource("/assets/hbm/models/block/book_guide.json") == null, "book_guide models are per facing");
        String[][] textures = {{"guide_front.png", "191"}, {"guide_back.png", "250"}, {"guide_top.png", "253"}, {"guide_bottom.png", "186"},
                {"guide_side_left.png", "207"}, {"guide_side_right.png", "209"}, {"wand_air.png", "653"}, {"wand_jigsaw.png", "5180"},
                {"wand_jigsaw_back.png", "599"}, {"wand_jigsaw_side.png", "629"}, {"wand_jigsaw_top.png", "625"}, {"wand_logic.png", "730"},
                {"wand_logic_top.png", "743"}, {"wand_loot.png", "595"}, {"wand_loot_top.png", "4264"}, {"wand_structure_save.png", "285"},
                {"wand_structure_load.png", "289"}, {"wand_tandem.png", "543"}, {"wand_tandem_back.png", "557"}, {"wand_tandem_side.png", "549"},
                {"wand_tandem_top.png", "562"}, {"floodlight.png", "774"}};
        for (String[] texture : textures) {
            InputStream in = resource("/assets/hbm/textures/block/" + texture[0]);
            h.assertTrue(in != null && in.readAllBytes().length == Integer.parseInt(texture[1]), texture[0] + " texture");
        }
        String[][] itemTextures = {{"book_guide.png", "319"}, {"wand.png", "211"}, {"wand_s.png", "220"}};
        for (String[] texture : itemTextures) {
            InputStream in = resource("/assets/hbm/textures/item/" + texture[0]);
            h.assertTrue(in != null && in.readAllBytes().length == Integer.parseInt(texture[1]), texture[0] + " item texture");
        }
        h.assertTrue(resource("/assets/hbm/textures/gui/book/book.png") != null && resource("/assets/hbm/textures/gui/book/rbmk16.png") != null, "book gui textures");
        JsonObject models = read("/assets/hbm/models/block/floodlight.json");
        h.assertTrue("forge:obj".equals(models.get("loader").getAsString()) && "hbm:models/lighting/floodlight.obj".equals(models.get("model").getAsString())
                && resource("/assets/hbm/models/lighting/floodlight.obj") != null && resource("/assets/hbm/textures/block/floodlight.png") != null, "floodlight obj");
        h.assertTrue(read("/assets/hbm/blockstates/floodlight.json").getAsJsonObject("variants").size() == 12, "floodlight variants");
        h.assertTrue(read("/assets/hbm/blockstates/spotlight_beam.json").getAsJsonObject("variants").size() == 3, "beam colors");
        h.assertTrue(read("/assets/hbm/blockstates/wand_structure.json").getAsJsonObject("variants").size() == 2, "structure variants");
        JsonObject tag = JsonParser.parseString(Files.readString(ROOT.resolve("src/main/resources/data/hbm/tags/blocks/wands1_mineable.json"))).getAsJsonObject();
        h.assertTrue(tag.getAsJsonArray("values").size() == 7, "mineable tag");
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        for (String code : codes) {
            JsonObject lang = JsonParser.parseString(Files.readString(ROOT.resolve("merge/wands1/lang_" + code + ".json"))).getAsJsonObject();
            h.assertTrue(lang.has("block.hbm.book_guide") && lang.has("block.hbm.floodlight") && lang.has("block.hbm.wand_air")
                    && lang.has("block.hbm.wand_jigsaw") && lang.has("block.hbm.wand_logic") && lang.has("block.hbm.wand_loot")
                    && lang.has("block.hbm.wand_structure.save") && lang.has("block.hbm.wand_structure.load")
                    && lang.has("block.hbm.wand_tandem") && lang.has("block.hbm.floodlight_beam") && lang.has("block.hbm.spotlight_beam")
                    && lang.has("item.hbm.guide_book") && lang.has("item.hbm.wand_k") && lang.has("item.hbm.wand_s")
                    && lang.has("book.test.cover") && lang.has("book.rbmk.title1") && lang.has("book.starter.page18"), code + " keys");
        }
        JsonObject en = JsonParser.parseString(Files.readString(ROOT.resolve("merge/wands1/lang_en_us.json"))).getAsJsonObject();
        h.assertTrue("Hbm's Nuclear Tech Mod Manual [LEGACY]".equals(en.get("block.hbm.book_guide").getAsString()), "guide name");
        h.assertTrue("Powered Floodlight".equals(en.get("block.hbm.floodlight").getAsString()), "floodlight name");
        h.assertTrue("Structure Wand Block (Air)".equals(en.get("block.hbm.wand_air").getAsString()), "air name");
        h.assertTrue("Structure Saving Block".equals(en.get("block.hbm.wand_structure.save").getAsString())
                && "Structure Loading Block".equals(en.get("block.hbm.wand_structure.load").getAsString()), "structure names");
        h.assertTrue("Guide Book".equals(en.get("item.hbm.guide_book").getAsString()) && "Construction Wand".equals(en.get("item.hbm.wand_k").getAsString())
                && "Structure Wand".equals(en.get("item.hbm.wand_s").getAsString()), "item names");
        h.assertTrue("HOW 2 SEX".equals(en.get("book.test.cover").getAsString()) && en.get("book.error.cover").getAsString().contains("\n"), "book text");
        JsonObject pt = JsonParser.parseString(Files.readString(ROOT.resolve("merge/wands1/lang_pt_br.json"))).getAsJsonObject();
        h.assertTrue("Feixe de Holofote (DEBUG)".equals(pt.get("block.hbm.floodlight_beam").getAsString())
                && "Varinha Tandem (DEBUG)".equals(pt.get("block.hbm.wand_tandem").getAsString()), "pt names");
        h.succeed();
    }

    private static InputStream resource(String path) {
        return WandsGameTests.class.getResourceAsStream(path);
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = resource(path)) {
            if (in == null) throw new IOException("Missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @GameTest(template = "empty", batch = "wands")
    public static void constructionWandAndWandAir(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 4, 6);
        WandAirBlock air = (WandAirBlock) block("wand_air");
        BlockState airState = air.defaultBlockState();
        h.assertTrue(!air.getShape(airState, h.getLevel(), h.absolutePos(POS), net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty(), "wand_air shape");
        h.assertTrue(air.getCollisionShape(airState, h.getLevel(), h.absolutePos(POS), net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty(), "wand_air collision");
        h.assertTrue(air.skipRendering(airState, airState, Direction.UP), "wand_air inner culling");
        // concrete before using crafting table as wand
        Player p = h.makeMockPlayer();
        ItemStack wand = new ItemStack(item("wand_k"));
        p.setItemInHand(InteractionHand.MAIN_HAND, wand);
        List<Component> freshTip = wand.getTooltipLines(p, TooltipFlag.NORMAL);
        h.assertTrue(freshTip.stream().anyMatch(c -> c.getString().equals("Creative-only item"))
                && freshTip.stream().anyMatch(c -> c.getString().equals("Positions not set!")), "wand tooltip");
        BlockPos savePos = h.absolutePos(new BlockPos(1, 1, 1));
        h.getLevel().setBlockAndUpdate(savePos, Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.WEST));
        useOn(h, p, wand, savePos, Direction.UP, true);
        CompoundTag tag = wand.getTag();
        h.assertTrue(tag != null && tag.getInt("block") == BuiltInRegistries.BLOCK.getId(Blocks.OAK_STAIRS) && tag.getInt("meta") == 0
                && tag.contains("state"), "wand saved block " + tag);
        // first corner at (2,2,2) relative, second at (3,2,3) relative -> 2x1x2 = 4 cells
        BlockPos a = h.absolutePos(new BlockPos(2, 2, 2));
        BlockPos b = h.absolutePos(new BlockPos(3, 2, 3));
        useOn(h, p, wand, a, Direction.UP, false);
        h.assertTrue(tag.getInt("x") == a.getX() && tag.getInt("y") == a.getY() && tag.getInt("z") == a.getZ(), "first pos");
        useOn(h, p, wand, b, Direction.UP, false);
        h.assertTrue(tag.getInt("x") == 0 && tag.getInt("y") == 0 && tag.getInt("z") == 0, "pos reset " + tag + " a=" + a + " b=" + b);
        for (BlockPos pos : List.of(a, a.east(), a.south(), b)) {
            BlockState placed = h.getLevel().getBlockState(pos);
            h.assertTrue(placed.is(Blocks.OAK_STAIRS) && placed.getValue(net.minecraft.world.level.block.StairBlock.FACING) == Direction.WEST, "fill " + pos);
        }
        // wand_air replaces only air
        tag.putInt("block", BuiltInRegistries.BLOCK.getId(air));
        tag.putInt("meta", 0);
        tag.remove("state");
        BlockPos c1 = h.absolutePos(new BlockPos(1, 3, 4));
        BlockPos c2 = h.absolutePos(new BlockPos(4, 3, 4));
        h.getLevel().setBlockAndUpdate(c1.east(), Blocks.STONE.defaultBlockState());
        for (int i = 0; i < 4; i++) h.getLevel().setBlockAndUpdate(c1.east(i), i == 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        useOn(h, p, wand, c1, Direction.UP, false);
        useOn(h, p, wand, c2, Direction.UP, false);
        h.assertTrue(h.getLevel().getBlockState(c1).is(air), "wand_air cell 0");
        h.assertTrue(h.getLevel().getBlockState(c1.east()).is(Blocks.STONE), "wand_air kept stone");
        h.assertTrue(h.getLevel().getBlockState(c1.east(2)).is(air) && h.getLevel().getBlockState(c1.east(3)).is(air), "wand_air air cells");
        // shift right-click air clears the saved block
        p.setItemInHand(InteractionHand.MAIN_HAND, wand);
        p.setShiftKeyDown(true);
        wand.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
        h.assertTrue(tag.getInt("block") == 0 && !tag.contains("state"), "cleared saved block");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void structureWandAndStructureBlock(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 5, 6);
        Player p = h.makeMockPlayer();
        ItemStack wand = new ItemStack(item("wand_s"));
        p.setItemInHand(InteractionHand.MAIN_HAND, wand);
        BlockPos a = h.absolutePos(new BlockPos(2, 2, 2));
        BlockPos b = h.absolutePos(new BlockPos(4, 4, 4));
        useOn(h, p, wand, a, Direction.UP, false);
        h.assertTrue(wand.getTag().getInt("x") == a.getX() && wand.getTag().getInt("y") == a.getY() && wand.getTag().getInt("z") == a.getZ(), "first pos");
        useOn(h, p, wand, b, Direction.UP, false);
        h.assertTrue(wand.getTag().getInt("x") == 0 && wand.getTag().getInt("y") == 0 && wand.getTag().getInt("z") == 0, "pos reset");
        BlockPos min = h.absolutePos(new BlockPos(2, 1, 2));
        h.assertTrue(h.getLevel().getBlockState(min).is(block("wand_structure")), "structure block placed");
        WandStructureEntity entity = (WandStructureEntity) h.getLevel().getBlockEntity(min);
        h.assertTrue(entity != null && entity.sizeX == 3 && entity.sizeY == 3 && entity.sizeZ == 3 && entity.blacklist.isEmpty(), "structure dims");
        // blacklist toggling through ItemWandS sneak-use on block
        BlockPos stonePos = h.absolutePos(new BlockPos(5, 1, 5));
        h.getLevel().setBlockAndUpdate(stonePos, Blocks.STONE.defaultBlockState());
        useOn(h, p, wand, stonePos, Direction.UP, true);
        h.assertTrue(StructureWandItem.getBlocks(wand).contains(new WandUtil.BlockMeta(Blocks.STONE, 0)) && wand.getTag().getIntArray("metas").length == 1, "blacklist add");
        useOn(h, p, wand, stonePos, Direction.UP, true);
        h.assertTrue(StructureWandItem.getBlocks(wand).isEmpty(), "blacklist remove");
        useOn(h, p, wand, stonePos, Direction.UP, true);
        useOn(h, p, wand, stonePos.south(), Direction.UP, true);
        p.setItemInHand(InteractionHand.MAIN_HAND, wand);
        p.setShiftKeyDown(true);
        wand.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
        h.assertTrue(StructureWandItem.getBlocks(wand).isEmpty() && wand.getTag().getList("blocks", 8).isEmpty(), "blacklist cleared");
        // structure block: held block toggles its blacklist, wand_air ignored, sneak passes
        h.setBlock(new BlockPos(2, 1, 2), block("wand_structure"));
        BlockPos relMin = h.absolutePos(new BlockPos(2, 1, 2));
        WandStructureBlock structure = (WandStructureBlock) block("wand_structure");
        WandStructureEntity struct = (WandStructureEntity) h.getLevel().getBlockEntity(relMin);
        useBlock(h, p, new ItemStack(Blocks.DIRT), relMin, Direction.UP, false);
        h.assertTrue(struct.blacklist.contains(new WandUtil.BlockMeta(Blocks.DIRT, 0)), "block blacklist add");
        useBlock(h, p, new ItemStack(item("wand_air")), relMin, Direction.UP, false);
        h.assertTrue(!struct.blacklist.contains(new WandUtil.BlockMeta(block("wand_air"), 0)) && struct.blacklist.size() == 1, "wand_air ignored");
        useBlock(h, p, new ItemStack(Blocks.DIRT), relMin, Direction.UP, false);
        h.assertTrue(struct.blacklist.isEmpty(), "block blacklist remove");
        // names and NBT round trip
        ItemStack save = WandStructureItem.stack(false);
        ItemStack load = WandStructureItem.stack(true);
        h.assertTrue("block.hbm.wand_structure.save".equals(save.getDescriptionId()) && "block.hbm.wand_structure.load".equals(load.getDescriptionId()), "structure item names");
        h.assertTrue(h.getLevel().getBlockState(relMin).getValue(WandStructureBlock.LOAD) == false && !WandStructureItem.isLoad(save) && WandStructureItem.isLoad(load), "structure states");
        struct.name = "demo";
        struct.sizeX = 5;
        struct.sizeY = 6;
        struct.sizeZ = 7;
        struct.blacklist.add(new WandUtil.BlockMeta(Blocks.STONE, 0));
        CompoundTag saved = struct.saveWithoutMetadata();
        h.assertTrue("demo".equals(saved.getString("name")) && saved.getInt("sizeX") == 5 && saved.getInt("sizeY") == 6 && saved.getInt("sizeZ") == 7
                && saved.getIntArray("blocks").length == 1 && saved.getIntArray("metas").length == 1, "structure nbt");
        struct.name = "";
        struct.sizeX = 1;
        struct.blacklist.clear();
        struct.load(saved);
        h.assertTrue("demo".equals(struct.name) && struct.sizeX == 5 && struct.sizeY == 6 && struct.sizeZ == 7
                && struct.blacklist.contains(new WandUtil.BlockMeta(Blocks.STONE, 0)), "structure load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void jigsawAndTandemConfig(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 4, 6);
        WandJigsawBlock jigsawBlock = (WandJigsawBlock) block("wand_jigsaw");
        WandTandemBlock tandemBlock = (WandTandemBlock) block("wand_tandem");
        Player p = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(new BlockPos(2, 2, 2));
        p.setYRot(0F);
        p.setPos(abs.getX() + 20, abs.getY(), abs.getZ() + 20);
        h.assertTrue(jigsawBlock.getStateForPlacement(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(jigsawBlock),
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false))).getValue(WandJigsawBlock.FACING) == Direction.NORTH, "jigsaw yaw 0");
        p.setYRot(90F);
        h.assertTrue(tandemBlock.getStateForPlacement(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(tandemBlock),
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false))).getValue(WandTandemBlock.FACING) == Direction.EAST, "tandem yaw 90");
        p.setYRot(-90F);
        h.assertTrue(jigsawBlock.getStateForPlacement(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(jigsawBlock),
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false))).getValue(WandJigsawBlock.FACING) == Direction.WEST, "jigsaw yaw 270");
        // jigsaw entity defaults and selection
        h.setBlock(new BlockPos(2, 2, 2), block("wand_jigsaw"));
        BlockPos jp = h.absolutePos(new BlockPos(2, 2, 2));
        WandJigsawEntity jigsaw = (WandJigsawEntity) h.getLevel().getBlockEntity(jp);
        h.assertTrue("default".equals(jigsaw.pool) && "default".equals(jigsaw.name) && "default".equals(jigsaw.target)
                && jigsaw.replaceBlock == Blocks.AIR && jigsaw.replaceMeta == 0 && jigsaw.selectionPriority == 0
                && jigsaw.placementPriority == 0 && jigsaw.isRollable, "jigsaw defaults");
        useBlock(h, p, new ItemStack(Blocks.STONE), jp, Direction.UP, false);
        h.assertTrue(jigsaw.replaceBlock == Blocks.STONE, "jigsaw stone");
        useBlock(h, p, new ItemStack(item("wand_air")), jp, Direction.UP, false);
        h.assertTrue(jigsaw.replaceBlock == Blocks.AIR, "jigsaw wand_air -> air");
        useBlock(h, p, new ItemStack(item("wand_logic")), jp, Direction.UP, false);
        h.assertTrue(jigsaw.replaceBlock == Blocks.AIR, "jigsaw structure item ignored");
        ItemStack wandS = new ItemStack(item("wand_s"));
        h.assertTrue(useBlock(h, p, wandS, jp, Direction.UP, false) == InteractionResult.PASS, "wand_s passes jigsaw");
        h.assertTrue(useBlock(h, p, new ItemStack(Blocks.STONE), jp, Direction.UP, true) == InteractionResult.PASS && jigsaw.replaceBlock == Blocks.AIR, "sneak passes");
        jigsaw.selectionPriority = 7;
        jigsaw.placementPriority = -3;
        jigsaw.pool = "test_pool";
        jigsaw.name = "n";
        jigsaw.target = "t";
        jigsaw.replaceBlock = Blocks.IRON_BLOCK;
        jigsaw.replaceMeta = 2;
        jigsaw.isRollable = false;
        CompoundTag jtag = jigsaw.saveWithoutMetadata();
        h.assertTrue(jtag.getInt("direction") == jigsawBlock.defaultBlockState().getValue(WandJigsawBlock.FACING).get3DDataValue()
                && jtag.getInt("selection") == 7 && jtag.getInt("placement") == -3 && "test_pool".equals(jtag.getString("pool"))
                && "n".equals(jtag.getString("name")) && "t".equals(jtag.getString("target"))
                && "minecraft:iron_block".equals(jtag.getString("block")) && jtag.getInt("meta") == 2 && !jtag.getBoolean("roll"), "jigsaw nbt");
        jigsaw.selectionPriority = 0;
        jigsaw.pool = "x";
        jigsaw.replaceBlock = Blocks.AIR;
        jigsaw.load(jtag);
        h.assertTrue(jigsaw.selectionPriority == 7 && "test_pool".equals(jigsaw.pool) && "n".equals(jigsaw.name)
                && jigsaw.replaceBlock == Blocks.IRON_BLOCK && jigsaw.replaceMeta == 2 && !jigsaw.isRollable, "jigsaw load");
        // tandem paper copy and arm data
        h.setBlock(new BlockPos(4, 2, 4), block("wand_tandem"));
        BlockPos tp = h.absolutePos(new BlockPos(4, 2, 4));
        WandTandemEntity tandem = (WandTandemEntity) h.getLevel().getBlockEntity(tp);
        h.assertTrue("default".equals(tandem.pool) && "default".equals(tandem.target) && tandem.replaceBlock == Blocks.AIR && tandem.isRollable && !tandem.isArmed, "tandem defaults");
        useBlock(h, p, new ItemStack(Blocks.STONE), tp, Direction.UP, false);
        h.assertTrue(tandem.replaceBlock == Blocks.STONE, "tandem stone");
        tandem.pool = "my_pool";
        tandem.target = "my_target";
        tandem.replaceBlock = Blocks.GOLD_BLOCK;
        tandem.replaceMeta = 1;
        tandem.isRollable = false;
        tandem.isArmed = true;
        tandem.structureName = "my_struct";
        ItemStack paper = new ItemStack(Items.PAPER);
        useBlock(h, p, paper, tp, Direction.UP, false);
        h.assertTrue(paper.hasTag() && "my_pool".equals(paper.getTag().getString("pool")) && "my_target".equals(paper.getTag().getString("target"))
                && "minecraft:gold_block".equals(paper.getTag().getString("block")) && paper.getTag().getInt("meta") == 1
                && !paper.getTag().getBoolean("roll") && !paper.getTag().contains("direction") && !paper.getTag().contains("isArmed")
                && !paper.getTag().contains("structure"), "paper copy nbt " + paper.getTag());
        // corrupting the block config and reusing the same paper restores it; armed data stays
        tandem.pool = "changed";
        tandem.target = "changed";
        tandem.replaceBlock = Blocks.DIRT;
        tandem.isRollable = true;
        useBlock(h, p, paper, tp, Direction.UP, false);
        h.assertTrue("my_pool".equals(tandem.pool) && "my_target".equals(tandem.target) && tandem.replaceBlock == Blocks.GOLD_BLOCK
                && tandem.replaceMeta == 1 && !tandem.isRollable && tandem.isArmed && "my_struct".equals(tandem.structureName), "paper paste");
        tandem.structureName = "my_struct";
        CompoundTag ttag = tandem.saveWithoutMetadata();
        h.assertTrue("my_pool".equals(ttag.getString("pool")) && "my_target".equals(ttag.getString("target"))
                && "minecraft:gold_block".equals(ttag.getString("block")) && ttag.getInt("meta") == 1 && !ttag.getBoolean("roll")
                && ttag.getBoolean("isArmed") && "my_struct".equals(ttag.getString("structure")) && ttag.contains("direction"), "tandem nbt");
        tandem.isArmed = false;
        tandem.structureName = "";
        tandem.pool = "";
        tandem.load(ttag);
        h.assertTrue(tandem.isArmed && "my_struct".equals(tandem.structureName) && "my_pool".equals(tandem.pool), "tandem load");
        tandem.serverTick();
        h.assertTrue(h.getLevel().getBlockState(tp).is(block("wand_tandem")), "tandem without jigsaw registry stays a placeholder");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void logicWandToolsAndReplace(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 4, 6);
        WandLogicBlock logicBlock = (WandLogicBlock) block("wand_logic");
        Player p = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(new BlockPos(2, 2, 2));
        float[] yaws = {0F, 90F, 180F, 270F};
        int[] rots = {3, 2, 0, 1};
        for (int i = 0; i < 4; i++) {
            p.setYRot(yaws[i]);
            h.assertTrue(logicBlock.getStateForPlacement(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(logicBlock),
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false))).getValue(WandLogicBlock.ROTATION) == rots[i], "logic rot " + i);
        }
        h.setBlock(new BlockPos(2, 2, 2), block("wand_logic"));
        BlockPos lp = h.absolutePos(new BlockPos(2, 2, 2));
        WandLogicEntity logic = (WandLogicEntity) h.getLevel().getBlockEntity(lp);
        h.assertTrue("FODDER_WAVE".equals(logic.actionID) && "PLAYER_CUBE_5".equals(logic.conditionID) && logic.interactionID == null
                && logic.disguise == null && logic.disguiseMeta == 0 && logic.placedRotation == 0 && !logic.triggerReplace, "logic defaults");
        p.setYRot(0F);
        logicBlock.setPlacedBy(h.getLevel(), lp, h.getLevel().getBlockState(lp), p, new ItemStack(logicBlock));
        h.assertTrue(logic.placedRotation == Direction.SOUTH.get3DDataValue(), "placed rotation south");
        p.setYRot(90F);
        logicBlock.setPlacedBy(h.getLevel(), lp, h.getLevel().getBlockState(lp), p, new ItemStack(logicBlock));
        h.assertTrue(logic.placedRotation == Direction.WEST.get3DDataValue(), "placed rotation west");
        p.setYRot(180F);
        logicBlock.setPlacedBy(h.getLevel(), lp, h.getLevel().getBlockState(lp), p, new ItemStack(logicBlock));
        h.assertTrue(logic.placedRotation == Direction.NORTH.get3DDataValue(), "placed rotation north");
        p.setYRot(-90F);
        logicBlock.setPlacedBy(h.getLevel(), lp, h.getLevel().getBlockState(lp), p, new ItemStack(logicBlock));
        h.assertTrue(logic.placedRotation == Direction.EAST.get3DDataValue(), "placed rotation east");
        // disguise
        useBlock(h, p, new ItemStack(Blocks.STONE), lp, Direction.UP, false);
        h.assertTrue(logic.disguise == Blocks.STONE && logic.disguiseMeta == 0, "logic disguise");
        useBlock(h, p, new ItemStack(Blocks.DIAMOND_BLOCK), lp, Direction.UP, true);
        h.assertTrue(logic.disguise == Blocks.STONE, "sneak keeps disguise");
        useBlock(h, p, new ItemStack(Items.STICK), lp, Direction.UP, false);
        h.assertTrue(logic.disguise == Blocks.STONE, "non block keeps disguise");
        // tools
        List<String> actions = LogicBlockActions.getActionNames();
        int a0 = actions.indexOf(logic.actionID);
        h.assertTrue(a0 >= 0 && a0 < actions.size() - 1, "action list start");
        p.setShiftKeyDown(false);
        h.assertTrue(logicBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER), "screwdriver");
        h.assertTrue(actions.get(a0 + 1).equals(logic.actionID), "action forward");
        p.setShiftKeyDown(true);
        logicBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(actions.get(a0).equals(logic.actionID), "action back");
        p.setShiftKeyDown(false);
        List<String> conditions = LogicBlockConditions.getConditionNames();
        int c0 = conditions.indexOf(logic.conditionID);
        logicBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
        h.assertTrue(conditions.get(Math.min(c0 + 1, conditions.size() - 1)).equals(logic.conditionID), "condition forward");
        List<String> interactions = LogicBlockInteractions.getInteractionNames();
        logicBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL);
        h.assertTrue(interactions.get(0).equals(logic.interactionID), "interaction first");
        h.assertTrue(!logicBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.TORCH), "torch unsupported");
        // settings round trip (original paste reads rotation from disguiseMeta)
        logic.placedRotation = 3;
        logic.disguiseMeta = 7;
        CompoundTag settings = logic.getSettings();
        h.assertTrue(settings.getInt("rotation") == 3 && settings.getInt("disguiseMeta") == 7
                && "minecraft:stone".equals(settings.getString("disguise")), "logic settings");
        logic.placedRotation = 0;
        logic.pasteSettings(settings, 0, h.getLevel(), p, lp.getX(), lp.getY(), lp.getZ());
        h.assertTrue(logic.placedRotation == 7 && logic.disguiseMeta == 7 && logic.disguise == Blocks.STONE, "logic paste settings");
        // full NBT round trip
        logic.actionID = "FODDER_WAVE";
        logic.conditionID = "PLAYER_CUBE_5";
        logic.placedRotation = 5;
        logic.disguiseMeta = 3;
        logic.triggerReplace = false;
        CompoundTag nbt = logic.saveWithoutMetadata();
        h.assertTrue(nbt.getBoolean("triggerReplace") == false && "FODDER_WAVE".equals(nbt.getString("actionID"))
                && nbt.getString("interactionID").equals(logic.interactionID)
                && nbt.getInt("rotation") == 5 && "minecraft:stone".equals(nbt.getString("disguise")) && nbt.getInt("disguiseMeta") == 3, "logic nbt");
        logic.actionID = "x";
        logic.placedRotation = 0;
        logic.load(nbt);
        h.assertTrue("FODDER_WAVE".equals(logic.actionID) && logic.placedRotation == 5 && logic.disguiseMeta == 3
                && logic.disguise == Blocks.STONE && nbt.getString("interactionID").equals(logic.interactionID), "logic load");
        // detonator trigger -> replacement
        h.assertTrue(logicBlock.explode(h.getLevel(), lp) == BombBlock.BombReturnCode.TRIGGERED && logic.triggerReplace, "logic explode");
        logic.serverTick();
        BlockState replaced = h.getLevel().getBlockState(lp);
        h.assertTrue(replaced.is(block("logic_block")), "logic replaced block " + replaced);
        LogicBlock.TileEntityLogicBlock real = (LogicBlock.TileEntityLogicBlock) h.getLevel().getBlockEntity(lp);
        h.assertTrue(real != null && "FODDER_WAVE".equals(real.actionID) && "PLAYER_CUBE_5".equals(real.conditionID)
                && logic.interactionID.equals(real.interactionID) && real.direction == Direction.EAST
                && real.disguise == Blocks.STONE && real.disguiseMeta == 3, "logic copied to real block");
        // no disguise -> invisible logic block and UNKNOWN/null direction
        h.setBlock(new BlockPos(4, 2, 4), block("wand_logic"));
        BlockPos lp2 = h.absolutePos(new BlockPos(4, 2, 4));
        WandLogicEntity logic2 = (WandLogicEntity) h.getLevel().getBlockEntity(lp2);
        logic2.placedRotation = 6;
        logic2.disguise = null;
        h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR);
        h.assertTrue(logicBlock.explode(h.getLevel(), lp2) == BombBlock.BombReturnCode.TRIGGERED, "second explode");
        logic2.serverTick();
        h.assertTrue(h.getLevel().getBlockState(lp2).is(block("logic_block_invis")), "logic invis replaced");
        LogicBlock.TileEntityLogicBlock real2 = (LogicBlock.TileEntityLogicBlock) h.getLevel().getBlockEntity(lp2);
        h.assertTrue(real2 != null && real2.direction == null && real2.disguise == null, "logic invis fields");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void lootWandToolsAndReplace(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 5, 6);
        WandLootBlock lootBlock = (WandLootBlock) block("wand_loot");
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(2, 2, 2), block("wand_loot"));
        BlockPos lp = h.absolutePos(new BlockPos(2, 2, 2));
        WandLootEntity loot = (WandLootEntity) h.getLevel().getBlockEntity(lp);
        h.assertTrue(loot.replaceBlock == WandUtil.decoLoot() && loot.replaceMeta == 0 && "LOOT_BOOKLET".equals(loot.poolName)
                && loot.minItems == 0 && loot.maxItems == 1 && loot.placedRotation == 0F && loot.lockMod == 0F
                && loot.lockCode == 0 && loot.cheesable && !loot.triggerReplace, "loot defaults");
        h.assertTrue(WandLootEntity.getPoolNames(true).size() == 14 && WandLootEntity.getPoolNames(false).size() == 50
                && "LOOT_BOOKLET".equals(WandLootEntity.getPoolNames(true).get(0)) && "POOL_SUPPLIES".equals(WandLootEntity.getPoolNames(false).get(0)), "pool names");
        p.setYRot(270F);
        lootBlock.setPlacedBy(h.getLevel(), lp, h.getLevel().getBlockState(lp), p, new ItemStack(lootBlock));
        h.assertTrue(loot.placedRotation == 270F, "loot placed rotation");
        // screwdriver min
        p.setShiftKeyDown(false);
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(loot.minItems == 1 && loot.maxItems == 1, "min 1");
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(loot.minItems == 2 && loot.maxItems == 2, "min 2");
        p.setShiftKeyDown(true);
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(loot.minItems == 1 && loot.maxItems == 2, "min back");
        // hand drill max
        p.setShiftKeyDown(false);
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL);
        h.assertTrue(loot.maxItems == 3, "max 3");
        p.setShiftKeyDown(true);
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL);
        h.assertTrue(loot.maxItems == 2 && loot.minItems == 1, "max back");
        for (int i = 0; i < 5; i++) lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL);
        h.assertTrue(loot.maxItems == 0 && loot.minItems == 0, "max clamp");
        // defuser pool cycling
        p.setShiftKeyDown(false);
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
        h.assertTrue("LOOT_CAPNUKE".equals(loot.poolName), "loot pool forward");
        p.setShiftKeyDown(true);
        lootBlock.onToolUse(h.getLevel(), p, lp, Direction.UP, 0, 0, 0, SpecialToolType.DEFUSER);
        h.assertTrue("LOOT_BOOKLET".equals(loot.poolName), "loot pool back");
        // block selection
        useBlock(h, p, new ItemStack(Blocks.CHEST), lp, Direction.UP, false);
        h.assertTrue(loot.replaceBlock == Blocks.CHEST && "POOL_SUPPLIES".equals(loot.poolName), "chest selection " + loot.poolName);
        useBlock(h, p, new ItemStack(WandUtil.decoLoot().asItem()), lp, Direction.UP, false);
        h.assertTrue(loot.replaceBlock == WandUtil.decoLoot() && "LOOT_BOOKLET".equals(loot.poolName), "deco_loot selection");
        useBlock(h, p, new ItemStack(Blocks.STONE), lp, Direction.UP, false);
        h.assertTrue(loot.replaceBlock == WandUtil.decoLoot(), "non lootable rejected");
        useBlock(h, p, new ItemStack(Blocks.CHEST), lp, Direction.UP, true);
        h.assertTrue(loot.replaceBlock == WandUtil.decoLoot(), "sneak click does not select");
        // nbt round trip
        loot.replaceBlock = Blocks.BARREL;
        loot.replaceMeta = 1;
        loot.minItems = 2;
        loot.maxItems = 5;
        loot.poolName = "LOOT_SUPPLIES";
        loot.placedRotation = 45F;
        loot.lockMod = 0.25F;
        loot.lockCode = 123;
        loot.cheesable = false;
        loot.triggerReplace = true;
        CompoundTag nbt = loot.saveWithoutMetadata();
        h.assertTrue("minecraft:barrel".equals(nbt.getString("block")) && nbt.getInt("meta") == 1 && nbt.getInt("min") == 2
                && nbt.getInt("max") == 5 && "LOOT_SUPPLIES".equals(nbt.getString("pool")) && nbt.getFloat("rot") == 45F
                && nbt.getInt("lockCode") == 123 && nbt.getFloat("lockMod") == 0.25F && !nbt.getBoolean("cheesable")
                && nbt.getBoolean("trigger"), "loot nbt");
        loot.replaceBlock = Blocks.AIR;
        loot.minItems = 0;
        loot.poolName = "";
        loot.load(nbt);
        h.assertTrue(loot.replaceBlock == Blocks.BARREL && loot.replaceMeta == 1 && loot.minItems == 2 && loot.maxItems == 5
                && "LOOT_SUPPLIES".equals(loot.poolName) && loot.placedRotation == 45F && loot.lockCode == 123
                && loot.lockMod == 0.25F && !loot.cheesable && loot.triggerReplace, "loot load");
        CompoundTag unknown = new CompoundTag();
        unknown.putString("block", "nope:missing");
        loot.load(unknown);
        h.assertTrue(loot.replaceBlock == WandUtil.decoLoot(), "unknown block defaults to deco_loot");
        // settings
        loot.replaceBlock = Blocks.CHEST;
        loot.replaceMeta = 2;
        loot.minItems = 1;
        loot.maxItems = 4;
        loot.poolName = "POOL_SUPPLIES";
        loot.lockCode = 5;
        loot.lockMod = 0.5F;
        loot.cheesable = true;
        CompoundTag settings = loot.getSettings();
        h.assertTrue(settings.getInt("replaceBlock") == BuiltInRegistries.BLOCK.getId(Blocks.CHEST) && settings.getInt("replaceMeta") == 2
                && settings.getInt("minItems") == 1 && settings.getInt("maxItems") == 4 && "POOL_SUPPLIES".equals(settings.getString("poolName"))
                && settings.getInt("lockCode") == 5 && settings.getFloat("lockMod") == 0.5F && settings.getBoolean("cheesable"), "loot settings");
        loot.replaceBlock = Blocks.AIR;
        loot.poolName = "";
        loot.pasteSettings(settings, 0, h.getLevel(), p, lp.getX(), lp.getY(), lp.getZ());
        h.assertTrue(loot.replaceBlock == Blocks.CHEST && loot.minItems == 1 && loot.maxItems == 4
                && "POOL_SUPPLIES".equals(loot.poolName) && loot.lockCode == 5 && loot.lockMod == 0.5F, "loot paste settings");
        // replacement with a container block
        h.setBlock(new BlockPos(2, 2, 2), block("wand_loot"));
        BlockPos lp2 = h.absolutePos(new BlockPos(2, 2, 2));
        WandLootEntity loot2 = (WandLootEntity) h.getLevel().getBlockEntity(lp2);
        loot2.replaceBlock = Blocks.CHEST;
        loot2.placedRotation = 90F;
        h.assertTrue(lootBlock.explode(h.getLevel(), lp2) == BombBlock.BombReturnCode.TRIGGERED && loot2.triggerReplace, "loot explode");
        loot2.serverTick();
        h.assertTrue(h.getLevel().getBlockState(lp2).is(Blocks.CHEST), "loot replaced with chest");
        h.assertTrue(h.getLevel().getBlockEntity(lp2) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity, "chest entity");
        // replacement with default deco_loot
        h.setBlock(new BlockPos(4, 2, 4), block("wand_loot"));
        BlockPos lp3 = h.absolutePos(new BlockPos(4, 2, 4));
        WandLootEntity loot3 = (WandLootEntity) h.getLevel().getBlockEntity(lp3);
        loot3.triggerReplace = true;
        loot3.serverTick();
        h.assertTrue(h.getLevel().getBlockState(lp3).is(WandUtil.decoLoot()), "loot replaced with deco_loot");
        h.assertTrue(h.getLevel().getBlockEntity(lp3) != null && !(h.getLevel().getBlockEntity(lp3) instanceof WandLootEntity), "deco_loot entity");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void floodlightRotationAndGeometry(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 6, 6);
        FloodlightBlock floodlightBlock = (FloodlightBlock) block("floodlight");
        Player p = h.makeMockPlayer();
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = h.absolutePos(rel);
        p.setPos(abs.getX() + 20, abs.getY(), abs.getZ() + 20);
        BlockState state = floodlightBlock.defaultBlockState().setValue(FloodlightBlock.FACING, Direction.UP);
        h.getLevel().setBlock(abs, state, 3);
        FloodlightEntity entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(entity.getMaxPower() == 5_000L && entity.getPower() == 0 && !entity.isOn && entity.delay == 0, "floodlight defaults");
        h.assertTrue(entity.canConnect(Direction.DOWN) && !entity.canConnect(Direction.UP) && !entity.canConnect(Direction.NORTH)
                && !entity.canConnect(null), "power port side");
        // facing UP (meta 1): yaw 0 + pitch -90 flips rotation 180 - (-90) = 270 -> stored -270 and sets horizontal
        p.setYRot(0F);
        p.setXRot(-90F);
        FloodlightBlock.setAngle(h.getLevel(), abs, p, true);
        entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(entity.rotation == -270F && h.getLevel().getBlockState(abs).getValue(FloodlightBlock.HORIZONTAL), "angle yaw0 " + entity.rotation);
        // yaw 180 i=2: horizontal stays true, no flip -> stored 90
        p.setYRot(180F);
        p.setXRot(-90F);
        FloodlightBlock.setAngle(h.getLevel(), abs, p, true);
        entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(entity.rotation == 90F, "angle yaw180 " + entity.rotation);
        // reset to non horizontal for ray tests
        h.getLevel().setBlock(abs, state, 3);
        entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        // stored -90 -> ray rotation 180 - (-90) = 270 degrees, straight up for index 7
        entity.rotation = -90F;
        // opaque ceiling 4 above; glass at 1 and water at 2 must not block
        BlockPos ceiling = h.absolutePos(rel.above(4));
        h.getLevel().setBlockAndUpdate(ceiling, Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(abs.above(1), Blocks.GLASS.defaultBlockState());
        h.getLevel().setBlockAndUpdate(abs.above(2), Blocks.WATER.defaultBlockState());
        BlockPos endpoint = entity.getRayEndpoint(7);
        h.assertTrue(abs.above(3).equals(endpoint), "center ray endpoint " + endpoint + " expected " + abs.above(3));
        // a block at 2 cells above blocks the ray (endpoint one cell above floodlight)
        h.getLevel().setBlockAndUpdate(abs.above(2), Blocks.STONE.defaultBlockState());
        h.assertTrue(abs.above(1).equals(entity.getRayEndpoint(7)), "blocked endpoint " + entity.getRayEndpoint(7));
        h.getLevel().setBlockAndUpdate(abs.above(2), Blocks.AIR.defaultBlockState());
        h.getLevel().setBlockAndUpdate(abs.above(1), Blocks.AIR.defaultBlockState());
        // screwdriver updates rotation without changing the horizontal bit and removes lit beams
        h.getLevel().setBlock(abs, state.setValue(FloodlightBlock.HORIZONTAL, true), 3);
        entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        entity.isOn = true;
        entity.lightPos[0] = abs.above(3);
        h.getLevel().setBlockAndUpdate(abs.above(3), block("floodlight_beam").defaultBlockState());
        p.setYRot(90F);
        p.setXRot(30F);
        h.assertTrue(floodlightBlock.onToolUse(h.getLevel(), p, abs, Direction.UP, 0, 0, 0, SpecialToolType.SCREWDRIVER), "screwdriver accepted");
        entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        // meta 1, i=1 flips 180-30=150 -> stored -150; horizontal bit unchanged
        h.assertTrue(entity.rotation == -150F && h.getLevel().getBlockState(abs).getValue(FloodlightBlock.HORIZONTAL), "screwdriver rotation " + entity.rotation);
        h.assertTrue(h.getLevel().getBlockState(abs.above(3)).isAir(), "screwdriver destroyed beam");
        h.assertTrue(!floodlightBlock.onToolUse(h.getLevel(), p, abs, Direction.UP, 0, 0, 0, SpecialToolType.HAND_DRILL), "non screwdriver rejected");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void floodlightPowerCycleAndBeam(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 6, 6);
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = h.absolutePos(rel);
        Block floodlight = block("floodlight");
        BlockState state = floodlight.defaultBlockState().setValue(FloodlightBlock.FACING, Direction.UP);
        h.getLevel().setBlock(abs, state, 3);
        FloodlightEntity entity = (FloodlightEntity) h.getLevel().getBlockEntity(abs);
        entity.rotation = -90F;
        // stone slab four blocks above catches all 15 rays at height +4
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) {
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x, rel.getY() + 4, z)), Blocks.STONE.defaultBlockState());
        }
        // redstone next to it does nothing
        h.getLevel().setBlockAndUpdate(abs.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        entity.tick();
        h.assertTrue(!entity.isOn && entity.power == 0, "no redstone activation");
        h.getLevel().setBlockAndUpdate(abs.east(), Blocks.AIR.defaultBlockState());
        entity.setPower(99L);
        entity.tick();
        h.assertTrue(!entity.isOn && entity.power == 99L && entity.delay == 0, "power under 100 does nothing");
        entity.setPower(100L);
        entity.tick();
        h.assertTrue(entity.isOn && entity.power == 0L, "power 100 turns on " + entity.power);
        BlockPos beamPos = abs.above(3);
        h.assertTrue(h.getLevel().getBlockState(beamPos).is(block("floodlight_beam")), "beam placed at " + beamPos);
        h.assertTrue(beamPos.equals(entity.lightPos[7]), "lightPos index 7");
        FloodlightBeamEntity beam = (FloodlightBeamEntity) h.getLevel().getBlockEntity(beamPos);
        h.assertTrue(beam != null && beam.cache == entity && beam.index >= 0 && beam.index < 15 && beam.sourceX == beamPos.getX()
                && beam.sourceY == beamPos.getY() && beam.sourceZ == beamPos.getZ(),
                "beam source set to beam pos " + (beam == null ? "null" : "cache=" + (beam.cache == entity) + " idx=" + beam.index
                        + " src=" + beam.sourceX + "," + beam.sourceY + "," + beam.sourceZ + " pos=" + beamPos + " light7=" + entity.lightPos[7]));
        int lit = 0;
        for (int i = 0; i < 15; i++) if (entity.lightPos[i] != null) lit++;
        h.assertTrue(lit == 15, "all 15 rays hit the slab, got " + lit);
        // no power next tick -> turns off, delay 60, beams removed
        entity.tick();
        h.assertTrue(!entity.isOn && entity.delay == 60 && h.getLevel().getBlockState(beamPos).isAir(), "turns off and removes beams");
        // power restored during delay: waits out the 60 ticks
        entity.setPower(100L);
        for (int i = 0; i < 60; i++) {
            entity.tick();
            h.assertTrue(!entity.isOn && entity.power == 100L, "delay holds at tick " + i);
        }
        entity.tick();
        h.assertTrue(entity.isOn && entity.power == 0L, "turns on after delay");
        h.assertTrue(h.getLevel().getBlockState(beamPos).is(block("floodlight_beam")), "beam back after delay");
        // NBT
        entity.rotation = -45F;
        entity.power = 1234L;
        entity.isOn = true;
        CompoundTag nbt = entity.saveWithoutMetadata();
        h.assertTrue(nbt.getFloat("rotation") == -45F && nbt.getLong("power") == 1234L && nbt.getBoolean("isOn"), "floodlight nbt");
        entity.rotation = 0F;
        entity.power = 0L;
        entity.isOn = false;
        entity.load(nbt);
        h.assertTrue(entity.rotation == -45F && entity.power == 1234L && entity.isOn, "floodlight load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void floodlightBeamLifetime(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 5, 6);
        h.setBlock(new BlockPos(2, 2, 2), block("floodlight"));
        BlockPos light = h.absolutePos(new BlockPos(2, 2, 2));
        FloodlightEntity floodlight = (FloodlightEntity) h.getLevel().getBlockEntity(light);
        floodlight.rotation = 90F;
        floodlight.isOn = true;
        h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(2, 5, 2)), Blocks.STONE.defaultBlockState());
        BlockPos beamPos = h.absolutePos(new BlockPos(2, 4, 2));
        floodlight.lightPos[7] = beamPos;
        h.getLevel().setBlockAndUpdate(beamPos, block("floodlight_beam").defaultBlockState());
        FloodlightBeamEntity beam = (FloodlightBeamEntity) h.getLevel().getBlockEntity(beamPos);
        h.assertTrue(beam != null, "beam entity");
        beam.setSource(floodlight, beamPos.getX(), beamPos.getY(), beamPos.getZ(), 7);
        CompoundTag nbt = beam.saveWithoutMetadata();
        h.assertTrue(nbt.getInt("sourceX") == beamPos.getX() && nbt.getInt("sourceY") == beamPos.getY()
                && nbt.getInt("sourceZ") == beamPos.getZ() && nbt.getInt("index") == 7, "beam nbt");
        // valid source, light still registered -> stays
        beam.updateBeam();
        h.assertTrue(h.getLevel().getBlockState(beamPos).is(block("floodlight_beam")), "valid beam stays");
        // source switches off -> removes itself
        floodlight.isOn = false;
        beam.updateBeam();
        h.assertTrue(h.getLevel().getBlockState(beamPos).isAir(), "unlit source removes beam");
        // orphan beam with no floodlight at source position removes itself
        BlockPos orphan = h.absolutePos(new BlockPos(4, 3, 4));
        h.getLevel().setBlockAndUpdate(orphan, block("floodlight_beam").defaultBlockState());
        FloodlightBeamEntity orphanBeam = (FloodlightBeamEntity) h.getLevel().getBlockEntity(orphan);
        orphanBeam.setSource(floodlight, orphan.getX(), orphan.getY(), orphan.getZ(), 0);
        orphanBeam.cache = null;
        orphanBeam.updateBeam();
        h.assertTrue(h.getLevel().getBlockState(orphan).isAir(), "orphan beam removed");
        // sourceY == 0 always removes
        BlockPos zero = h.absolutePos(new BlockPos(1, 3, 1));
        h.getLevel().setBlockAndUpdate(zero, block("floodlight_beam").defaultBlockState());
        FloodlightBeamEntity zeroBeam = (FloodlightBeamEntity) h.getLevel().getBlockEntity(zero);
        zeroBeam.sourceY = 0;
        zeroBeam.updateBeam();
        h.assertTrue(h.getLevel().getBlockState(zero).isAir(), "zero sourceY removed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void spotlightBeamDirectionsAndNbt(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 3, 6);
        SpotlightBeamBlock beamBlock = (SpotlightBeamBlock) block("spotlight_beam");
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = h.absolutePos(rel);
        h.getLevel().setBlock(abs, beamBlock.defaultBlockState(), 3);
        h.assertTrue(beamBlock.defaultBlockState().getValue(SpotlightBeamBlock.COLOR) == 0, "default color");
        h.assertTrue(SpotlightBeamBlock.getDirections(h.getLevel(), abs).isEmpty(), "no initial directions");
        int[] flags = {1, 2, 4, 8, 16, 32};
        int expected = 0;
        Direction[] dirs = Direction.values();
        for (int i = 0; i < dirs.length; i++) {
            h.assertTrue(SpotlightBeamBlock.flag(dirs[i]) == flags[i], "flag " + dirs[i]);
            expected |= flags[i];
            h.assertTrue(SpotlightBeamBlock.setDirection(h.getLevel(), abs, dirs[i], true) == expected, "set " + dirs[i]);
            h.assertTrue(SpotlightBeamBlock.getDirections(h.getLevel(), abs).size() == i + 1, "count " + dirs[i]);
        }
        h.assertTrue(expected == 63 && SpotlightBeamBlock.getDirections(63).size() == 6, "all six bits");
        h.assertTrue(SpotlightBeamBlock.applyDirection(63, Direction.WEST, false) == 47, "clear west");
        h.assertTrue(SpotlightBeamBlock.applyDirection(0, Direction.EAST, true) == 32, "east bit");
        h.assertTrue(SpotlightBeamBlock.setDirection(h.getLevel(), abs, Direction.DOWN, false) == 62, "clear down");
        SpotlightBeamEntity entity = (SpotlightBeamEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(entity.metadata == 62, "entity metadata");
        entity.metadata = 21;
        CompoundTag nbt = entity.saveWithoutMetadata();
        h.assertTrue(nbt.getInt("meta") == 21, "beam entity nbt");
        entity.metadata = 0;
        entity.load(nbt);
        h.assertTrue(entity.metadata == 21 && SpotlightBeamBlock.getDirections(h.getLevel(), abs).size() == 3, "beam entity load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wands")
    public static void spotlightBeamPropagation(GameTestHelper h) {
        clear(h, 0, 1, 0, 6, 4, 4);
        Block beam = block("spotlight_beam");
        BlockPos origin = h.absolutePos(new BlockPos(1, 2, 2));
        SpotlightBeamBlock.propagateBeam(h.getLevel(), origin, Direction.EAST, 5, 2);
        for (int i = 1; i <= 4; i++) {
            BlockPos pos = origin.east(i);
            h.assertTrue(h.getLevel().getBlockState(pos).is(beam), "beam cell " + i);
            h.assertTrue(h.getLevel().getBlockState(pos).getValue(SpotlightBeamBlock.COLOR) == 2, "color " + i);
            h.assertTrue((((SpotlightBeamEntity) h.getLevel().getBlockEntity(pos)).metadata & 32) == 32, "east bit " + i);
        }
        h.assertTrue(h.getLevel().getBlockState(origin.east(5)).isAir(), "length decrements before placing");
        // merge a second source from the east going west
        BlockPos origin2 = origin.east(5);
        SpotlightBeamBlock.propagateBeam(h.getLevel(), origin2, Direction.WEST, 6, 2);
        for (int i = 1; i <= 4; i++) {
            BlockPos pos = origin.east(i);
            h.assertTrue(h.getLevel().getBlockState(pos).is(beam), "merged beam " + i);
            int meta = ((SpotlightBeamEntity) h.getLevel().getBlockEntity(pos)).metadata;
            h.assertTrue(meta == (32 | 16), "merged bits " + meta);
        }
        // removing the west source only clears the west bits
        SpotlightBeamBlock.unpropagateBeam(h.getLevel(), origin2, Direction.WEST);
        for (int i = 1; i <= 4; i++) {
            BlockPos pos = origin.east(i);
            h.assertTrue(h.getLevel().getBlockState(pos).is(beam), "east source still lights " + i);
            h.assertTrue(((SpotlightBeamEntity) h.getLevel().getBlockEntity(pos)).metadata == 32, "only east bit " + i);
        }
        // removing the east source deletes the whole chain
        SpotlightBeamBlock.unpropagateBeam(h.getLevel(), origin, Direction.EAST);
        for (int i = 1; i <= 4; i++) h.assertTrue(h.getLevel().getBlockState(origin.east(i)).isAir(), "removed cell " + i);
        // obstacle blocks propagation
        BlockPos blocked = origin.east(3);
        h.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        SpotlightBeamBlock.propagateBeam(h.getLevel(), origin, Direction.EAST, 5, 0);
        h.assertTrue(h.getLevel().getBlockState(origin.east(1)).is(beam) && h.getLevel().getBlockState(origin.east(2)).is(beam), "before obstacle");
        h.assertTrue(h.getLevel().getBlockState(origin.east(3)).is(Blocks.STONE) && h.getLevel().getBlockState(origin.east(4)).isAir(), "stopped at obstacle");
        h.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        SpotlightBeamBlock.unpropagateBeam(h.getLevel(), origin, Direction.EAST);
        // onRemove at an interior cell cleans up everything downstream through neighborChanged-style unpropagation
        SpotlightBeamBlock.propagateBeam(h.getLevel(), origin, Direction.EAST, 5, 0);
        BlockPos mid = origin.east(2);
        h.getLevel().setBlock(mid, Blocks.AIR.defaultBlockState(), 3);
        h.assertTrue(h.getLevel().getBlockState(origin.east(1)).is(beam), "upstream stays");
        h.assertTrue(h.getLevel().getBlockState(origin.east(2)).isAir() && h.getLevel().getBlockState(origin.east(3)).isAir()
                && h.getLevel().getBlockState(origin.east(4)).isAir(), "downstream removed");
        // neighborChanged on a plain beam chain is safe
        h.getLevel().setBlockAndUpdate(origin.west(), Blocks.STONE.defaultBlockState());
        h.getLevel().getBlockState(origin.east(1)).neighborChanged(h.getLevel(), origin.east(1), Blocks.STONE, origin.west(), false);
        h.succeed();
    }
}
