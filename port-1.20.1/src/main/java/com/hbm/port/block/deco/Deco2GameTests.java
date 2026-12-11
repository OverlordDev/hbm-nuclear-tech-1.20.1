package com.hbm.port.block.deco;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.colored.ColoredConcreteRegistration;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Deco2GameTests {
    private static final Object[][] BLOCKS = {
            {"asphalt", Deco2Registration.ASPHALT, 15.0F, 120.0F, 0},
            {"asphalt_light", Deco2Registration.ASPHALT_LIGHT, 15.0F, 120.0F, 15},
            {"reinforced_brick", Deco2Registration.REINFORCED_BRICK, 15.0F, 300.0F, 0},
            {"reinforced_glass", Deco2Registration.REINFORCED_GLASS, 2.0F, 25.0F, 0},
            {"reinforced_glass_pane", Deco2Registration.REINFORCED_GLASS_PANE, 2.0F, 25.0F, 0},
            {"reinforced_light", Deco2Registration.REINFORCED_LIGHT, 15.0F, 80.0F, 15},
            {"reinforced_sand", Deco2Registration.REINFORCED_SAND, 15.0F, 40.0F, 0},
            {"reinforced_lamp_off", Deco2Registration.REINFORCED_LAMP_OFF, 15.0F, 80.0F, 0},
            {"reinforced_lamp_on", Deco2Registration.REINFORCED_LAMP_ON, 15.0F, 80.0F, 15},
            {"reinforced_laminate", Deco2Registration.REINFORCED_LAMINATE, 15.0F, 300.0F, 0},
            {"reinforced_laminate_pane", Deco2Registration.REINFORCED_LAMINATE_PANE, 15.0F, 300.0F, 0},
            {"concrete_asbestos", Deco2Registration.CONCRETE_ASBESTOS, 15.0F, 150.0F, 0},
            {"concrete_rebar", Deco2Registration.CONCRETE_REBAR, 50.0F, 240.0F, 0},
            {"concrete_super", Deco2Registration.CONCRETE_SUPER, 150.0F, 1000.0F, 0},
            {"concrete_super_broken", Deco2Registration.CONCRETE_SUPER_BROKEN, 10.0F, 20.0F, 0},
            {"brick_concrete_marked", Deco2Registration.BRICK_CONCRETE_MARKED, 15.0F, 160.0F, 0},
            {"brick_obsidian", Deco2Registration.BRICK_OBSIDIAN, 15.0F, 120.0F, 0},
            {"brick_light", Deco2Registration.BRICK_LIGHT, 5.0F, 20.0F, 0},
            {"brick_compound", Deco2Registration.BRICK_COMPOUND, 15.0F, 400.0F, 0},
            {"ducrete_smooth", Deco2Registration.DUCRETE_SMOOTH, 20.0F, 500.0F, 0},
            {"ducrete", Deco2Registration.DUCRETE, 20.0F, 500.0F, 0},
            {"brick_ducrete", Deco2Registration.BRICK_DUCRETE, 15.0F, 750.0F, 0},
            {"reinforced_ducrete", Deco2Registration.REINFORCED_DUCRETE, 20.0F, 1000.0F, 0},
    };

    private static final String[] NO_SPAWN = {
            "concrete_asbestos", "concrete_rebar", "ducrete_smooth", "ducrete", "brick_ducrete", "reinforced_ducrete"
    };

    private static final String[] TEXTURES = {
            "asphalt", "asphalt_light", "reinforced_brick", "reinforced_glass", "reinforced_glass_pane",
            "reinforced_glass_pane_edge", "reinforced_light", "reinforced_sand", "reinforced_lamp_off",
            "reinforced_lamp_on", "reinforced_laminate", "reinforced_laminate_pane", "reinforced_laminate_pane_edge",
            "concrete_asbestos", "concrete_rebar", "concrete_super", "concrete_super_broken",
            "concrete_super_m0", "concrete_super_m1", "concrete_super_m2", "concrete_super_m3",
            "brick_concrete_marked", "brick_obsidian", "brick_light", "brick_compound", "brick_concrete",
            "ducrete", "ducrete_tile", "brick_ducrete", "reinforced_ducrete"
    };

    @GameTest(template = "empty")
    public static void deco2BlocksMatchOriginalProperties(GameTestHelper helper) {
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
            if (state.getLightEmission() != (int) entry[4]) {
                helper.fail("Block " + name + " has the wrong light level");
                return;
            }
            if (state.getSoundType() != SoundType.STONE) {
                helper.fail("Block " + name + " does not keep the original stone step sound");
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
    public static void deco2PickaxeTagContainsEveryBlock(GameTestHelper helper) {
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
    public static void deco2NoSpawnOnlyWhereOriginalDid(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (String name : NO_SPAWN) {
            Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, name));
            BlockState state = block.defaultBlockState();
            if (state.isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE)
                    || block.isValidSpawn(state, helper.getLevel(), pos, SpawnPlacements.Type.ON_GROUND, EntityType.ZOMBIE)) {
                helper.fail("hbm:" + name + " must not allow mob spawning");
                return;
            }
        }
        boolean normalSpawn = Blocks.STONE.defaultBlockState().isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE);
        for (Object[] entry : BLOCKS) {
            String name = (String) entry[0];
            if (Arrays.asList(NO_SPAWN).contains(name)) continue;
            // 1.20's default spawn predicate also rejects blocks that emit light 14 or more, so the
            // light-emitting variants cannot be compared with plain stone; their light level itself
            // is checked in deco2BlocksMatchOriginalProperties. Panes are not full blocks, so they are
            // not spawn surfaces in 1.20 either, which matches the 1.7.10 BlockPane behaviour.
            if ((int) entry[4] > 0) continue;
            Block block = (Block) ((RegistryObject<?>) entry[1]).get();
            if (block instanceof NtmGlassPaneBlock) continue;
            if (block.defaultBlockState().isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE) != normalSpawn) {
                helper.fail("hbm:" + name + " changed the default mob spawning behaviour");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2GlassAndPanesKeepOriginalTransparency(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block[] glass = {Deco2Registration.REINFORCED_GLASS.get(), Deco2Registration.REINFORCED_LAMINATE.get()};
        for (Block block : glass) {
            BlockState state = block.defaultBlockState();
            if (state.canOcclude() || state.isSolidRender(helper.getLevel(), pos) || state.isViewBlocking(helper.getLevel(), pos)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " must stay see-through");
                return;
            }
            if (state.getLightBlock(helper.getLevel(), pos) != 0) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " must keep the original light opacity of 0");
                return;
            }
        }
        Block[] panes = {Deco2Registration.REINFORCED_GLASS_PANE.get(), Deco2Registration.REINFORCED_LAMINATE_PANE.get()};
        for (Block block : panes) {
            BlockState state = block.defaultBlockState();
            if (!state.hasProperty(NtmGlassPaneBlock.NORTH) || !state.hasProperty(NtmGlassPaneBlock.WATERLOGGED)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " is not a pane");
                return;
            }
            if (state.canOcclude() || state.isSolidRender(helper.getLevel(), pos)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " must stay see-through");
                return;
            }
            if (state.getLightBlock(helper.getLevel(), pos) != 1) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " must keep the original light opacity of 1");
                return;
            }
            NtmGlassPaneBlock pane = (NtmGlassPaneBlock) block;
            if (!pane.attachesTo(Deco2Registration.REINFORCED_GLASS.get().defaultBlockState(), false)
                    || !pane.attachesTo(Deco2Registration.REINFORCED_LAMINATE.get().defaultBlockState(), false)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " does not connect to the NTM glass blocks");
                return;
            }
            if (pane.attachesTo(Blocks.COBBLESTONE.defaultBlockState(), false)
                    || !pane.attachesTo(Blocks.COBBLESTONE.defaultBlockState(), true)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(block) + " lost the normal pane connection rules");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2ModelsUseOriginalRenderPass(GameTestHelper helper) {
        JsonObject glass = readResource(helper, "/assets/hbm/models/block/reinforced_glass.json");
        if (glass == null) return;
        if (!"minecraft:cutout".equals(string(glass, "render_type")) || !"hbm:block/reinforced_glass".equals(texture(glass, "all"))) {
            helper.fail("Reinforced glass model does not keep the original render pass and texture");
            return;
        }
        JsonObject laminate = readResource(helper, "/assets/hbm/models/block/reinforced_laminate.json");
        if (laminate == null) return;
        if (!"minecraft:translucent".equals(string(laminate, "render_type"))) {
            helper.fail("Reinforced laminate model is not translucent");
            return;
        }
        String[][] panes = {{"reinforced_glass_pane", "minecraft:cutout"}, {"reinforced_laminate_pane", "minecraft:translucent"}};
        for (String[] pane : panes) {
            JsonObject model = readResource(helper, "/assets/hbm/models/block/" + pane[0] + "_post.json");
            if (model == null) return;
            if (!pane[1].equals(string(model, "render_type"))) {
                helper.fail("Pane " + pane[0] + " does not keep the original render pass");
                return;
            }
            JsonObject state = readResource(helper, "/assets/hbm/blockstates/" + pane[0] + ".json");
            if (state == null) return;
            if (!state.has("multipart")) {
                helper.fail("Pane " + pane[0] + " blockstate is not a multipart pane state");
                return;
            }
        }
        JsonObject marked = readResource(helper, "/assets/hbm/models/block/brick_concrete_marked.json");
        if (marked == null) return;
        if (!"hbm:block/brick_concrete".equals(texture(marked, "end"))
                || !"hbm:block/brick_concrete_marked".equals(texture(marked, "side"))) {
            helper.fail("Marked concrete bricks do not use the original pillar layout");
            return;
        }
        JsonObject superState = readResource(helper, "/assets/hbm/blockstates/concrete_super.json");
        if (superState == null) return;
        JsonObject variants = superState.getAsJsonObject("variants");
        for (int damage = 0; damage < 16; damage++) {
            if (!variants.has("damage=" + damage)) {
                helper.fail("Uber concrete blockstate is missing damage=" + damage);
                return;
            }
        }
        for (String tex : TEXTURES) {
            if (Deco2GameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + tex + ".png") == null) {
                helper.fail("Missing texture hbm:block/" + tex);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2AsphaltKeepsOriginalSpeedBoost(GameTestHelper helper) {
        if (AsphaltBlock.SPEED != 1.5D) {
            helper.fail("Asphalt no longer uses the original 1.5 speed factor");
            return;
        }
        Player player = helper.makeMockPlayer();
        player.setDeltaMovement(0.2D, -0.1D, 0.3D);
        AsphaltBlock.applySpeed(player);
        Vec3 motion = player.getDeltaMovement();
        if (Math.abs(motion.x - 0.3D) > 1.0E-6 || Math.abs(motion.y + 0.1D) > 1.0E-6 || Math.abs(motion.z - 0.45D) > 1.0E-6) {
            helper.fail("Asphalt speed boost changed the wrong motion components: " + motion);
            return;
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = Deco2Registration.ASPHALT.get().defaultBlockState();
        player.setDeltaMovement(0.2D, 0.0D, 0.2D);
        player.xxa = 1.0F;
        Deco2Registration.ASPHALT.get().stepOn(helper.getLevel(), pos, state, player);
        if (Math.abs(player.getDeltaMovement().x - 0.2D) > 1.0E-6) {
            helper.fail("Asphalt must only change the client-side motion, like the original");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2ReinforcedLampFollowsRedstone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        Block off = Deco2Registration.REINFORCED_LAMP_OFF.get();
        Block on = Deco2Registration.REINFORCED_LAMP_ON.get();
        if (((ReinforcedLampBlock) off).isLit() || !((ReinforcedLampBlock) on).isLit()) {
            helper.fail("Reinforced lamp variants are wired to the wrong light state");
            return;
        }
        level.setBlock(pos, off.defaultBlockState(), 2);
        level.setBlock(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        if (!level.getBlockState(pos).is(on)) {
            helper.fail("Powered reinforced lamp did not switch to the lit variant");
            return;
        }
        level.setBlock(pos.east(), Blocks.AIR.defaultBlockState(), 3);
        BlockState lit = level.getBlockState(pos);
        on.tick(lit, level, pos, level.random);
        if (!level.getBlockState(pos).is(off)) {
            helper.fail("Unpowered reinforced lamp did not switch back to the unlit variant");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2UberConcreteDecaysLikeOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        Block block = Deco2Registration.CONCRETE_SUPER.get();
        if (!(block instanceof UberConcreteBlock concrete)) {
            helper.fail("Uber concrete is not using the decay block class");
            return;
        }
        if (!block.defaultBlockState().isRandomlyTicking()) {
            helper.fail("Uber concrete does not random tick");
            return;
        }
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2);
        for (Direction direction : UberConcreteBlock.sides()) {
            level.setBlock(pos.relative(direction), Blocks.STONE.defaultBlockState(), 2);
        }
        level.setBlock(pos, block.defaultBlockState(), 2);
        concrete.randomTick(block.defaultBlockState(), level, pos, level.random);
        if (level.getBlockState(pos).getValue(UberConcreteBlock.DAMAGE) != 1) {
            helper.fail("Uber concrete did not advance from damage 0 to damage 1");
            return;
        }
        BlockState broken = block.defaultBlockState().setValue(UberConcreteBlock.DAMAGE, UberConcreteBlock.MAX_DAMAGE);
        level.setBlock(pos, broken, 2);
        for (int attempt = 0; attempt < 500 && level.getBlockState(pos).is(block); attempt++) {
            concrete.randomTick(level.getBlockState(pos), level, pos, level.random);
        }
        if (!level.getBlockState(pos).is(Deco2Registration.CONCRETE_SUPER_BROKEN.get())) {
            helper.fail("Uber concrete at damage 15 did not collapse into moldy debris");
            return;
        }
        if (!(Deco2Registration.CONCRETE_SUPER_BROKEN.get() instanceof FallingBlock)) {
            helper.fail("Moldy debris is not a falling block");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2MarkedBricksWriteTheWarning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Block block = Deco2Registration.BRICK_CONCRETE_MARKED.get();
        BlockState state = block.defaultBlockState();
        Player player = helper.makeMockPlayer();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        InteractionResult result = block.use(state, level, pos, player, InteractionHand.MAIN_HAND, hit);
        if (result != InteractionResult.SUCCESS) {
            helper.fail("Marked concrete bricks did not react to a right click");
            return;
        }
        if (WritingBlock.message().length != 10) {
            helper.fail("Marked concrete bricks no longer write the ten original warning lines");
            return;
        }
        player.setShiftKeyDown(true);
        if (block.use(state, level, pos, player, InteractionHand.MAIN_HAND, hit) != InteractionResult.PASS) {
            helper.fail("Marked concrete bricks must stay silent while sneaking");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2CraftingRecipesMatchOriginal(GameTestHelper helper) {
        checkShaped(helper, "brick_light", new String[]{"FBF", "BFB", "FBF"},
                Map.of('F', Items.OAK_FENCE, 'B', Blocks.BRICKS), Deco2Registration.BRICK_LIGHT.get(), 4);
        checkShaped(helper, "reinforced_brick", new String[]{"FBF", "BFB", "FBF"},
                Map.of('F', Items.IRON_BARS, 'B', DecoRegistration.BRICK_CONCRETE.get()), Deco2Registration.REINFORCED_BRICK.get(), 4);
        checkShaped(helper, "reinforced_glass", new String[]{"FBF", "BFB", "FBF"},
                Map.of('F', Items.IRON_BARS, 'B', Items.GLASS), Deco2Registration.REINFORCED_GLASS.get(), 4);
        checkShaped(helper, "reinforced_glass_pane", new String[]{"   ", "GGG", "GGG"},
                Map.of('G', Deco2Registration.REINFORCED_GLASS.get()), Deco2Registration.REINFORCED_GLASS_PANE.get(), 16);
        checkShaped(helper, "reinforced_laminate_pane", new String[]{"   ", "LLL", "LLL"},
                Map.of('L', Deco2Registration.REINFORCED_LAMINATE.get()), Deco2Registration.REINFORCED_LAMINATE_PANE.get(), 16);
        checkShaped(helper, "reinforced_light", new String[]{"FFF", "FBF", "FFF"},
                Map.of('F', Items.IRON_BARS, 'B', Items.GLOWSTONE), Deco2Registration.REINFORCED_LIGHT.get(), 1);
        checkShaped(helper, "reinforced_lamp_off", new String[]{"FFF", "FBF", "FFF"},
                Map.of('F', Items.IRON_BARS, 'B', Items.REDSTONE_LAMP), Deco2Registration.REINFORCED_LAMP_OFF.get(), 1);
        checkShaped(helper, "reinforced_sand", new String[]{"FBF", "BFB", "FBF"},
                Map.of('F', Items.IRON_BARS, 'B', Items.SANDSTONE), Deco2Registration.REINFORCED_SAND.get(), 4);
        checkShaped(helper, "brick_obsidian", new String[]{"FBF", "BFB", "FBF"},
                Map.of('F', Items.IRON_BARS, 'B', Items.OBSIDIAN), Deco2Registration.BRICK_OBSIDIAN.get(), 4);
        checkShaped(helper, "ducrete", new String[]{"DD", "DD"},
                Map.of('D', Deco2Registration.DUCRETE_SMOOTH.get()), Deco2Registration.DUCRETE.get(), 4);
        checkShaped(helper, "brick_ducrete_from_smooth", new String[]{"CDC", "DLD", "CDC"},
                Map.of('D', Deco2Registration.DUCRETE_SMOOTH.get(), 'C', Items.CLAY_BALL, 'L', HbmPort.PLATE_LEAD.get()),
                Deco2Registration.BRICK_DUCRETE.get(), 4);
        checkShaped(helper, "brick_ducrete_from_ducrete", new String[]{"CDC", "DLD", "CDC"},
                Map.of('D', Deco2Registration.DUCRETE.get(), 'C', Items.CLAY_BALL, 'L', HbmPort.PLATE_LEAD.get()),
                Deco2Registration.BRICK_DUCRETE.get(), 4);
        checkShaped(helper, "reinforced_ducrete", new String[]{"DSD", "SUS", "DSD"},
                Map.of('D', Deco2Registration.BRICK_DUCRETE.get(), 'S', HbmPort.PLATE_STEEL.get(),
                        'U', BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "billet_u238"))),
                Deco2Registration.REINFORCED_DUCRETE.get(), 4);
        checkShapeless(helper, "asphalt_light", new ItemLike[]{Deco2Registration.ASPHALT.get(), Items.GLOWSTONE_DUST},
                Deco2Registration.ASPHALT_LIGHT.get(), 1);
        checkShapeless(helper, "asphalt", new ItemLike[]{Deco2Registration.ASPHALT_LIGHT.get()},
                Deco2Registration.ASPHALT.get(), 1);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2LootTablesMatchOriginalDrops(GameTestHelper helper) {
        JsonObject glass = readResource(helper, "/data/hbm/loot_tables/blocks/reinforced_glass.json");
        if (glass == null) return;
        if (!lootHasSilkTouch(glass)) {
            helper.fail("Reinforced glass must only drop itself with silk touch");
            return;
        }
        JsonObject paneLoot = readResource(helper, "/data/hbm/loot_tables/blocks/reinforced_glass_pane.json");
        if (paneLoot == null) return;
        if (paneLoot.getAsJsonArray("pools").size() != 0) {
            helper.fail("Reinforced glass panes must not drop anything");
            return;
        }
        JsonObject lamp = readResource(helper, "/data/hbm/loot_tables/blocks/reinforced_lamp_on.json");
        if (lamp == null) return;
        if (!lootDropsItem(lamp, "hbm:reinforced_lamp_off")) {
            helper.fail("The lit reinforced lamp must drop the unlit variant");
            return;
        }
        JsonObject laminate = readResource(helper, "/data/hbm/loot_tables/blocks/reinforced_laminate.json");
        if (laminate == null) return;
        if (!lootDropsItem(laminate, "hbm:reinforced_laminate")) {
            helper.fail("Reinforced laminate must drop itself");
            return;
        }
        for (Object[] entry : BLOCKS) {
            String name = (String) entry[0];
            if (readResource(helper, "/data/hbm/loot_tables/blocks/" + name + ".json") == null) return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco2KeepsExistingBlocksAndSkipsUnportedOnes(GameTestHelper helper) {
        if (BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, "brick_asbestos"))) {
            helper.fail("brick_asbestos needs the unported BlockOutgas system and must stay absent");
            return;
        }
        if (BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, "brick_forgotten"))) {
            helper.fail("brick_forgotten needs the unported forgotten-brick mechanics and must stay absent");
            return;
        }
        Object[][] existing = {
                {"reinforced_stone", DecoRegistration.REINFORCED_STONE.get()},
                {"concrete", DecoRegistration.CONCRETE.get()},
                {"concrete_smooth", DecoRegistration.CONCRETE_SMOOTH.get()},
                {"brick_concrete", DecoRegistration.BRICK_CONCRETE.get()},
                {"brick_fire", HbmPort.BRICK_FIRE.get()},
                {"concrete_colored_white", ColoredConcreteRegistration.block("white").get()},
        };
        for (Object[] entry : existing) {
            Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, (String) entry[0]));
            if (block != entry[1]) {
                helper.fail("hbm:" + entry[0] + " was registered a second time");
                return;
            }
        }
        helper.succeed();
    }

    private static void checkShaped(GameTestHelper helper, String id, String[] pattern, Map<Character, ? extends ItemLike> keys, Block expected, int count) {
        var grid = new TransientCraftingContainer(mockMenu(), 3, 3);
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

    private static void checkShapeless(GameTestHelper helper, String id, ItemLike[] ingredients, Block expected, int count) {
        var grid = new TransientCraftingContainer(mockMenu(), 3, 3);
        for (int index = 0; index < ingredients.length; index++) grid.setItem(index, new ItemStack(ingredients[index]));
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
        if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + id + " does not match its original ingredients");
            return;
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(expected.asItem()) || result.getCount() != count) {
            helper.fail("Recipe " + id + " returned " + result + " instead of " + count + "x " + expected.asItem());
        }
    }

    private static AbstractContainerMenu mockMenu() {
        return new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
    }

    private static boolean lootDropsItem(JsonObject loot, String item) {
        for (var pool : loot.getAsJsonArray("pools")) {
            for (var entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                JsonObject object = entry.getAsJsonObject();
                if (object.has("name") && item.equals(object.get("name").getAsString())) return true;
            }
        }
        return false;
    }

    private static boolean lootHasSilkTouch(JsonObject loot) {
        for (var pool : loot.getAsJsonArray("pools")) {
            JsonArray conditions = pool.getAsJsonObject().getAsJsonArray("conditions");
            for (var condition : conditions) {
                JsonObject object = condition.getAsJsonObject();
                if (!"minecraft:match_tool".equals(string(object, "condition"))) continue;
                JsonObject predicate = object.getAsJsonObject("predicate");
                if (predicate.has("enchantments") && predicate.toString().contains("minecraft:silk_touch")) return true;
            }
        }
        return false;
    }

    private static JsonObject readResource(GameTestHelper helper, String path) {
        try (InputStream stream = Deco2GameTests.class.getResourceAsStream(path)) {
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
