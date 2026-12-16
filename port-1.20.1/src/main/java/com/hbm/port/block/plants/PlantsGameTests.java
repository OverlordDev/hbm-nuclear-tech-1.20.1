package com.hbm.port.block.plants;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.radiation.RadiationBlocksRegistration;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.rbmk.RbmkOutgasserRecipes;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlantsGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    private static final String[] DEAD = {"plant_dead", "plant_dead_grass", "plant_dead_flower", "plant_dead_bigflower", "plant_dead_fern"};
    private static final String[] FLOWERS = {"plant_flower", "plant_flower_tobacco", "plant_flower_nightshade", "plant_flower_weed", "plant_flower_cd0", "plant_flower_cd1"};
    private static final String[] TALL = {"plant_tall", "plant_tall_cd2", "plant_tall_cd3", "plant_tall_cd4"};
    private static final String[] ALL = {"plant_dead", "plant_dead_grass", "plant_dead_flower", "plant_dead_bigflower", "plant_dead_fern",
            "plant_flower", "plant_flower_tobacco", "plant_flower_nightshade", "plant_flower_weed", "plant_flower_cd0", "plant_flower_cd1",
            "plant_tall", "plant_tall_cd2", "plant_tall_cd3", "plant_tall_cd4",
            "plant_reeds", "vine_phosphor", "mush", "mush_block", "mush_block_stem"};
    private static final String[] PLANT_ITEMS = {"plant_item", "plant_item_rope", "plant_item_mustardwillow"};

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Block block(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(name));
        if (block == null) throw new IllegalStateException("Missing block " + name);
        return block;
    }

    private static Item item(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(name.contains(":") ? new ResourceLocation(name) : id(name));
        if (item == null) throw new IllegalStateException("Missing item " + name);
        return item;
    }

    private static ItemStack stack(String name) {
        if (name.contains(":")) {
            ResourceLocation key = new ResourceLocation(name);
            return new ItemStack(ForgeRegistries.ITEMS.getValue(key));
        }
        return new ItemStack(item(name));
    }

    private static ItemStack silkPick() {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
        stack.enchant(Enchantments.SILK_TOUCH, 1);
        return stack;
    }

    private static void clearItems(GameTestHelper h, BlockPos abs, double radius) {
        for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(radius))) entity.discard();
    }

    private static List<ItemStack> drops(GameTestHelper h, BlockState state, BlockPos abs, ItemStack tool) {
        return Block.getDrops(state, h.getLevel(), abs, null, null, tool);
    }

    private static boolean oneDrop(List<ItemStack> drops, Item expected) {
        return drops.size() == 1 && drops.get(0).is(expected) && drops.get(0).getCount() == 1;
    }

    private static Player player(GameTestHelper h, BlockPos abs, boolean creative) {
        return new Player(h.getLevel(), abs, 0F, new GameProfile(UUID.randomUUID(), "plants")) {
            @Override public boolean isCreative() { return creative; }
            @Override public boolean isSpectator() { return false; }
        };
    }

    private static BlockPlaceContext context(GameTestHelper h, BlockPos abs, Block block) {
        Player player = h.makeMockPlayer();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
    }

    private static void placeTall(GameTestHelper h, BlockPos rel, String name) {
        Block tall = block(name);
        BlockPos abs = h.absolutePos(rel);
        h.setBlock(rel.above(), Blocks.AIR);
        h.setBlock(rel, tall);
        BlockState lower = h.getLevel().getBlockState(abs);
        tall.setPlacedBy(h.getLevel(), abs, lower, null, new ItemStack(tall));
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void registrationsValuesAndShapes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        for (String name : ALL) {
            Block b = block(name);
            Item it = item(name);
            BlockState s = b.defaultBlockState();
            boolean huge = name.startsWith("mush_block");
            float hardness = name.equals("vine_phosphor") ? 0.5F : huge ? 0.2F : 0F;
            int light = name.equals("mush") ? 7 : huge ? 15 : 0;
            h.assertTrue(it instanceof BlockItem bi && bi.getBlock() == b && b.asItem() == it, name + " registration");
            h.assertTrue(s.getDestroySpeed(level, abs) == hardness && b.getExplosionResistance() == hardness, name + " strength");
            h.assertTrue(s.getSoundType() == SoundType.GRASS && s.getLightEmission() == light, name + " sound/light");
            h.assertTrue(s.getMapColor(level, abs) == MapColor.PLANT && s.getPistonPushReaction() == PushReaction.DESTROY, name + " material");
            h.assertTrue(s.requiresCorrectToolForDrops() == name.equals("vine_phosphor"), name + " tool requirement");
            h.assertTrue(s.canOcclude() == huge, name + " occlusion");
            h.assertTrue(s.getCollisionShape(level, abs).isEmpty() == !huge, name + " collision");
            if (name.equals("mush")) {
                h.assertTrue(s.getShape(level, abs).bounds().equals(new AABB(0.3F, 0F, 0.3F, 0.7F, 0.4F, 0.7F)), "mush selection box");
            } else {
                h.assertTrue(Block.isShapeFullBlock(s.getShape(level, abs)), name + " selection box");
            }
            if (huge) h.assertTrue(Block.isShapeFullBlock(s.getCollisionShape(level, abs)), name + " collision box");
            boolean ticking = name.startsWith("plant_flower") || name.startsWith("plant_tall") || name.equals("mush");
            h.assertTrue(s.isRandomlyTicking() == ticking, name + " random ticking");
            h.assertTrue(s.isFlammable(level, abs, Direction.UP) == name.equals("vine_phosphor"), name + " flammability");
        }
        for (String name : PLANT_ITEMS) {
            Item it = item(name);
            h.assertTrue(!(it instanceof BlockItem) && it.canFitInsideContainerItems(), name + " item");
        }
        for (String name : DEAD) h.assertTrue(!(block(name) instanceof IPlantable), name + " plantable");
        for (String name : FLOWERS) {
            h.assertTrue(block(name) instanceof IPlantable p && p.getPlantType(level, abs) == PlantType.PLAINS
                    && p.getPlant(level, abs) == block(name).defaultBlockState(), name + " plantable");
        }
        for (String name : TALL) {
            h.assertTrue(block(name) instanceof IPlantable p && p.getPlantType(level, abs) == PlantType.PLAINS
                    && p.getPlant(level, abs) == block(name).defaultBlockState(), name + " plantable");
        }
        h.assertTrue(block("mush") instanceof IPlantable p && p.getPlantType(level, abs) == PlantType.CAVE
                && p.getPlant(level, abs) == block("mush").defaultBlockState(), "mush plantable");
        h.assertTrue(!com.hbm.port.config.HbmConfig.enableMyceliumSpread(), "mycelium config default");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void deadAndFlowerSupport(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block dead = block("plant_dead");
        Block flower = block("plant_flower");
        String[] validDead = {"minecraft:grass_block", "minecraft:dirt", "hbm:waste_earth", "hbm:dirt_dead", "hbm:dirt_oily"};
        for (String soil : validDead) {
            level.setBlockAndUpdate(abs.below(), stackState(soil));
            h.assertTrue(dead.defaultBlockState().canSurvive(level, abs), "dead on " + soil);
            boolean expectedFlower = soil.equals("minecraft:grass_block") || soil.equals("minecraft:dirt")
                    || soil.equals("hbm:dirt_dead") || soil.equals("hbm:dirt_oily");
            h.assertTrue(flower.defaultBlockState().canSurvive(level, abs) == expectedFlower, "flower support " + soil);
        }
        level.setBlockAndUpdate(abs.below(), Blocks.FARMLAND.defaultBlockState());
        h.assertTrue(flower.defaultBlockState().canSurvive(level, abs), "flower on farmland");
        for (String soil : new String[]{"minecraft:stone", "minecraft:farmland", "minecraft:coarse_dirt", "minecraft:podzol", "minecraft:air"}) {
            level.setBlockAndUpdate(abs.below(), stackState(soil));
            h.assertTrue(!dead.defaultBlockState().canSurvive(level, abs), "dead invalid " + soil);
            if (!soil.equals("minecraft:farmland") && !soil.equals("minecraft:air")) {
                h.assertTrue(!flower.defaultBlockState().canSurvive(level, abs), "flower invalid " + soil);
            }
        }
        level.setBlockAndUpdate(abs.below(), Blocks.WATER.defaultBlockState());
        h.assertTrue(!flower.defaultBlockState().canSurvive(level, abs), "flower invalid water");
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(abs, dead.defaultBlockState());
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        h.assertBlockPresent(Blocks.AIR, POS);
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(abs, flower.defaultBlockState());
        level.setBlockAndUpdate(abs.below(), Blocks.STONE.defaultBlockState());
        h.assertBlockPresent(Blocks.AIR, POS);
        h.succeed();
    }

    private static BlockState stackState(String name) {
        if (name.contains(":")) {
            ResourceLocation key = new ResourceLocation(name);
            Block block = ForgeRegistries.BLOCKS.getValue(key);
            return block == null ? Blocks.AIR.defaultBlockState() : block.defaultBlockState();
        }
        return block(name).defaultBlockState();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void flowerGrowthAndBonemeal(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BlockPos soil = abs.below();
        level.setBlockAndUpdate(soil, Blocks.GRASS_BLOCK.defaultBlockState());
        Block weed = block("plant_flower_weed");
        level.setBlockAndUpdate(abs, weed.defaultBlockState());
        BlockState weedState = level.getBlockState(abs);
        h.assertTrue(((BonemealableBlock) weed).isValidBonemealTarget(level, abs, weedState, false), "weed target");
        ((BonemealableBlock) weed).performBonemeal(level, RandomSource.create(1), abs, weedState);
        h.assertTrue(level.getBlockState(abs).is(block("plant_tall"))
                && level.getBlockState(abs.above()).is(block("plant_tall"))
                && level.getBlockState(abs.above()).getValue(BlockTallPlant.HALF) == DoubleBlockHalf.UPPER, "weed grows tall");

        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(soil, DecoRegistration.DIRT_DEAD.get().defaultBlockState());
        level.setBlockAndUpdate(abs, weed.defaultBlockState());
        weedState = level.getBlockState(abs);
        ((BonemealableBlock) weed).performBonemeal(level, RandomSource.create(1), abs, weedState);
        h.assertBlockPresent(block("plant_dead"), POS);
        h.assertBlockPresent(Blocks.AIR, POS.above());

        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(soil, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(abs, block("plant_flower_cd0").defaultBlockState());
        Block cd0 = block("plant_flower_cd0");
        BlockPos water = abs.west().below();
        h.assertTrue(!((BonemealableBlock) cd0).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd0 needs water");
        level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        h.assertTrue(((BonemealableBlock) cd0).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd0 water");
        ((BonemealableBlock) cd0).performBonemeal(level, RandomSource.create(1), abs, level.getBlockState(abs));
        h.assertBlockPresent(block("plant_flower_cd1"), POS);
        Block cd1 = block("plant_flower_cd1");
        h.assertTrue(((BonemealableBlock) cd1).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd1 target");
        ((BonemealableBlock) cd1).performBonemeal(level, RandomSource.create(1), abs, level.getBlockState(abs));
        h.assertTrue(level.getBlockState(abs).is(block("plant_tall_cd2"))
                && level.getBlockState(abs.above()).is(block("plant_tall_cd2"))
                && level.getBlockState(abs.above()).getValue(BlockTallPlant.HALF) == DoubleBlockHalf.UPPER, "cd1 grows tall cd2");
        level.setBlockAndUpdate(abs.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(abs, cd1.defaultBlockState());
        h.assertTrue(!((BonemealableBlock) cd1).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd1 blocked above");
        level.setBlockAndUpdate(abs, block("plant_flower").defaultBlockState());
        Block foxglove = block("plant_flower");
        h.assertTrue(((BonemealableBlock) foxglove).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "foxglove target");
        clearItems(h, abs, 4D);
        ((BonemealableBlock) foxglove).performBonemeal(level, RandomSource.create(1), abs, level.getBlockState(abs));
        h.assertBlockPresent(foxglove, POS);
        boolean spawned = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2D)).stream()
                .anyMatch(e -> e.getItem().is(foxglove.asItem()));
        h.assertTrue(spawned, "non-growing flower drops itself without breaking");
        // Random ticks only advance weed/cd0/cd1, never foxglove.
        BlockState foxState = level.getBlockState(abs);
        for (int i = 0; i < 50; i++) foxState.randomTick(level, abs, RandomSource.create(i));
        h.assertBlockPresent(foxglove, POS);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void flowerAndDeadDrops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        for (String name : DEAD) h.assertTrue(drops(h, block(name).defaultBlockState(), abs, ItemStack.EMPTY).isEmpty(), name + " no drops");
        for (String name : FLOWERS) {
            String expected = name.equals("plant_flower_cd1") ? "plant_flower_cd0" : name;
            h.assertTrue(oneDrop(drops(h, block(name).defaultBlockState(), abs, ItemStack.EMPTY), item(expected)), name + " drops " + expected);
            h.assertTrue(oneDrop(drops(h, block(name).defaultBlockState(), abs, silkPick()), item(expected)), name + " silk drops " + expected);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void tallPlantPlacementAndGrowth(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        for (String name : TALL) {
            level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
            Block tall = block(name);
            BlockState placed = tall.getStateForPlacement(context(h, abs, tall));
            h.assertTrue(placed != null && placed.is(tall) && placed.getValue(BlockTallPlant.HALF) == DoubleBlockHalf.LOWER, name + " placement state");
            level.setBlockAndUpdate(abs.above(), Blocks.STONE.defaultBlockState());
            h.assertTrue(tall.getStateForPlacement(context(h, abs, tall)) == null, name + " blocked above");
            level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
            BlockItem item = (BlockItem) tall.asItem();
            h.assertTrue(item.place(context(h, abs, tall)).consumesAction(), name + " item place");
            h.assertTrue(level.getBlockState(abs).is(tall) && level.getBlockState(abs.above()).is(tall)
                    && level.getBlockState(abs.above()).getValue(BlockTallPlant.HALF) == DoubleBlockHalf.UPPER, name + " two halves");
            h.assertTrue(level.getBlockState(abs.above()).canSurvive(level, abs.above()), name + " upper survives");
        }
        // CD2 -> CD3 and CD3 -> CD4 require water + polluted soil for CD3; CD3 clears soil to dirt.
        Block cd2 = block("plant_tall_cd2");
        Block cd3 = block("plant_tall_cd3");
        Block cd4 = block("plant_tall_cd4");
        placeTall(h, POS, "plant_tall_cd2");
        h.assertTrue(!((BonemealableBlock) cd2).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd2 needs water");
        level.setBlockAndUpdate(abs.west().below(), Blocks.WATER.defaultBlockState());
        h.assertTrue(((BonemealableBlock) cd2).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd2 target");
        ((BonemealableBlock) cd2).performBonemeal(level, RandomSource.create(1), abs, level.getBlockState(abs));
        h.assertTrue(level.getBlockState(abs).is(cd3) && level.getBlockState(abs.above()).is(cd3), "cd2 grows to cd3");
        h.assertTrue(!((BonemealableBlock) cd3).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd3 needs dead soil");
        level.setBlockAndUpdate(abs.below(), DecoRegistration.DIRT_OILY.get().defaultBlockState());
        h.assertTrue(((BonemealableBlock) cd3).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd3 target");
        ((BonemealableBlock) cd3).performBonemeal(level, RandomSource.create(1), abs, level.getBlockState(abs));
        h.assertTrue(level.getBlockState(abs).is(cd4) && level.getBlockState(abs.above()).is(cd4), "cd3 grows to cd4");
        h.assertTrue(level.getBlockState(abs.below()).is(Blocks.DIRT), "cd3 clears soil to dirt");
        h.assertTrue(!((BonemealableBlock) cd4).isValidBonemealTarget(level, abs, level.getBlockState(abs), false), "cd4 mature");
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
        // Weed on dead soil dies to dead bigflower; CD2 on dead soil does not die (needsOil).
        level.setBlockAndUpdate(abs.below(), DecoRegistration.DIRT_DEAD.get().defaultBlockState());
        placeTall(h, POS, "plant_tall");
        Block weed = block("plant_tall");
        BlockState weedState = level.getBlockState(abs);
        for (int i = 0; i < 200 && level.getBlockState(abs).is(weed); i++) weedState.randomTick(level, abs, RandomSource.create(i));
        h.assertBlockPresent(block("plant_dead_bigflower"), POS);
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
        placeTall(h, POS, "plant_tall_cd2");
        BlockState cd2State = level.getBlockState(abs);
        for (int i = 0; i < 100; i++) {
            if (!level.getBlockState(abs).is(cd2)) break;
            cd2State.randomTick(level, abs, RandomSource.create(i));
        }
        h.assertTrue(level.getBlockState(abs).is(cd2) || level.getBlockState(abs).is(cd3), "cd2 does not die on dead soil");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void tallPlantDropsAndCutting(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        for (String name : TALL) {
            Block tall = block(name);
            String flower = name.equals("plant_tall") ? "plant_flower_weed" : "plant_flower_cd0";
            BlockState lower = tall.defaultBlockState();
            BlockState upper = lower.setValue(BlockTallPlant.HALF, DoubleBlockHalf.UPPER);
            h.assertTrue(oneDrop(drops(h, lower, abs, ItemStack.EMPTY), item(flower)), name + " lower drop");
            List<ItemStack> upperDrops = drops(h, upper, abs, ItemStack.EMPTY);
            if (name.equals("plant_tall_cd4")) {
                h.assertTrue(upperDrops.size() == 2 && upperDrops.get(0).is(item("plant_flower_cd0"))
                        && upperDrops.get(0).getCount() == 1 && upperDrops.get(1).is(item("plant_item_mustardwillow"))
                        && upperDrops.get(1).getCount() >= 3 && upperDrops.get(1).getCount() <= 6, "cd4 upper drops");
            } else {
                h.assertTrue(oneDrop(upperDrops, item(flower)), name + " upper drop");
            }
            h.assertTrue(oneDrop(drops(h, lower, abs, silkPick()), item(flower)), name + " silk lower drop");
        }
        // Cutting upper converts a valid lower back to its flower; no upper drop.
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        placeTall(h, POS, "plant_tall_cd2");
        clearItems(h, abs, 4D);
        level.destroyBlock(abs.above(), false);
        h.assertBlockPresent(block("plant_flower_cd0"), POS);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2D)).isEmpty(), "cut leaves no drop");
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        placeTall(h, POS, "plant_tall");
        level.destroyBlock(abs.above(), false);
        h.assertBlockPresent(block("plant_flower_weed"), POS);
        // Breaking lower drops the top too unless creative; cd4 upper adds 3-6 mustard willow.
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
        placeTall(h, POS, "plant_tall_cd4");
        clearItems(h, abs, 4D);
        Player survival = player(h, abs, false);
        block("plant_tall_cd4").playerWillDestroy(level, abs, level.getBlockState(abs), survival);
        List<ItemEntity> spawned = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2D));
        int flowers = 0, willows = 0;
        for (ItemEntity e : spawned) {
            if (e.getItem().is(item("plant_flower_cd0"))) flowers += e.getItem().getCount();
            if (e.getItem().is(item("plant_item_mustardwillow"))) willows += e.getItem().getCount();
        }
        h.assertTrue(flowers == 1 && willows >= 3 && willows <= 6, "harvest top drop");
        for (ItemEntity e : spawned) e.discard();
        clearItems(h, abs, 4D);
        Player creative = player(h, abs, true);
        block("plant_tall_cd4").playerWillDestroy(level, abs, level.getBlockState(abs), creative);
        h.assertBlockPresent(Blocks.AIR, POS.above());
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2D)).isEmpty(), "creative clears top");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void reedsAndDeadAndColumnSupport(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block reeds = block("plant_reeds");
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        h.assertTrue(!reeds.defaultBlockState().canSurvive(level, abs), "reeds needs water");
        level.setBlockAndUpdate(abs.below(), Blocks.WATER.defaultBlockState());
        h.assertTrue(reeds.defaultBlockState().canSurvive(level, abs), "reeds on water");
        level.setBlockAndUpdate(abs, reeds.defaultBlockState());
        h.assertTrue(oneDrop(drops(h, reeds.defaultBlockState(), abs, ItemStack.EMPTY), Items.STICK), "reeds stick");
        h.assertTrue(oneDrop(drops(h, reeds.defaultBlockState(), abs, silkPick()), Items.STICK), "reeds silk stick");
        ItemStack fortune = new ItemStack(Items.IRON_PICKAXE);
        fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);
        h.assertTrue(oneDrop(drops(h, reeds.defaultBlockState(), abs, fortune), Items.STICK), "reeds fortune stick");
        h.assertTrue(reeds.defaultBlockState().getCollisionShape(level, abs).isEmpty(), "reeds collision");
        clearItems(h, abs, 3D);
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        h.assertBlockPresent(Blocks.AIR, POS);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2D)).isEmpty(), "reeds support loss no drop");
        h.assertTrue(reeds instanceof BlockReeds && !reeds.defaultBlockState().isRandomlyTicking(), "reeds class/ticking");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void vineAppearanceSupportSlowAndShearing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block vine = block("vine_phosphor");
        level.setBlockAndUpdate(abs.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        BlockState placed = vine.getStateForPlacement(context(h, abs, vine));
        h.assertTrue(placed != null && placed.is(vine) && placed.getValue(BlockHangingVine.END) == 2, "vine placed hanging over air");
        level.setBlockAndUpdate(abs, placed);
        level.setBlockAndUpdate(abs.below(), Blocks.STONE.defaultBlockState());
        h.assertTrue(level.getBlockState(abs).getValue(BlockHangingVine.END) == 1, "vine ground when below solid");
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        h.assertTrue(level.getBlockState(abs).getValue(BlockHangingVine.END) == 2, "vine hang when below air");
        level.setBlockAndUpdate(abs.below(), Blocks.WATER.defaultBlockState());
        h.assertTrue(level.getBlockState(abs).getValue(BlockHangingVine.END) == 3, "vine other when below water");
        level.setBlock(abs.below(), vine.defaultBlockState().setValue(BlockHangingVine.END, 0), 2);
        vine.neighborChanged(level.getBlockState(abs), level, abs, vine, abs.below(), false);
        h.assertTrue(level.getBlockState(abs).getValue(BlockHangingVine.END) == 0, "vine base with vine below");
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        h.assertTrue(level.getBlockState(abs).getValue(BlockHangingVine.END) == 2, "vine returns hanging");
        h.assertTrue(vine.defaultBlockState().canSurvive(level, abs), "vine chain support allowed");
        Entity cow = h.spawn(EntityType.COW, POS.east(2));
        cow.setDeltaMovement(1D, 1D, 1D);
        cow.fallDistance = 10F;
        level.getBlockState(abs).entityInside(level, abs, cow);
        h.assertTrue(cow.getDeltaMovement().x == 0.5D && cow.getDeltaMovement().y == 0.5D && cow.getDeltaMovement().z == 0.5D
                && cow.fallDistance == 0F, "vine slows entity and resets fall distance");
        cow.discard();
        Player player = h.makeMockPlayer();
        ItemStack shears = new ItemStack(Items.SHEARS);
        h.assertTrue(((BlockHangingVine) vine).isShearable(shears, level, abs)
                && ((BlockHangingVine) vine).onSheared(player, shears, level, abs, 0).size() == 1
                && ((BlockHangingVine) vine).onSheared(player, shears, level, abs, 0).get(0).is(vine.asItem()), "vine shearing");
        h.assertTrue(oneDrop(drops(h, vine.defaultBlockState(), abs, ItemStack.EMPTY), vine.asItem()), "vine loot");
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        h.assertTrue(vine.canHarvestBlock(level.getBlockState(abs), level, abs, player), "shears harvest vine");
        player.setItemInHand(InteractionHand.MAIN_HAND, silkPick());
        h.assertTrue(vine.canHarvestBlock(level.getBlockState(abs), level, abs, player), "silk harvest vine");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!vine.canHarvestBlock(level.getBlockState(abs), level, abs, player), "hand cannot harvest vine");
        clearItems(h, abs, 3D);
        level.setBlockAndUpdate(abs.above(), Blocks.AIR.defaultBlockState());
        h.assertBlockPresent(Blocks.AIR, POS);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2D)).isEmpty(), "vine support loss no drop");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void mushSupportShapeBonemealAndDrops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block mush = block("mush");
        BlockState state = mush.defaultBlockState();
        level.setBlockAndUpdate(abs.below(), Blocks.STONE.defaultBlockState());
        h.assertTrue(state.canSurvive(level, abs), "mush on sturdy stone");
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        h.assertTrue(state.canSurvive(level, abs), "mush on dirt");
        level.setBlockAndUpdate(abs.below(), Blocks.WATER.defaultBlockState());
        h.assertTrue(!state.canSurvive(level, abs), "mush rejects water");
        Block[] waste = {DecoRegistration.WASTE_EARTH.get(), DecoRegistration.WASTE_MYCELIUM.get(), RadiationBlocksRegistration.ORE.get(),
                RadiationBlocksRegistration.RED_ORE.get(), RadiationBlocksRegistration.WASTE.get(), RadiationBlocksRegistration.PAINTED.get(),
                RadiationBlocksRegistration.VITRIFIED.get()};
        for (Block w : waste) {
            level.setBlockAndUpdate(abs.below(), w.defaultBlockState());
            h.assertTrue(state.canSurvive(level, abs), "mush on " + w);
        }
        level.setBlockAndUpdate(abs.below(), Blocks.DIRT.defaultBlockState());
        h.assertTrue(((BonemealableBlock) mush).isValidBonemealTarget(level, abs, state, false), "mush bonemeal target");
        for (long seed = 0; seed < 20; seed++) {
            boolean expected = RandomSource.create(seed).nextFloat() < 0.4D;
            h.assertTrue(((BonemealableBlock) mush).isBonemealSuccess(level, RandomSource.create(seed), abs, state) == expected,
                    "mush bonemeal chance seed " + seed);
        }
        h.assertTrue(oneDrop(drops(h, state, abs, ItemStack.EMPTY), mush.asItem()), "mush normal drop");
        h.assertTrue(oneDrop(drops(h, state, abs, silkPick()), mush.asItem()), "mush silk drop");
        clearItems(h, abs, 3D);
        level.setBlockAndUpdate(abs, state);
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        h.assertBlockPresent(Blocks.AIR, POS);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void hugeMushroomGrowthPickAndDrops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        Block mush = block("mush");
        Block cap = block("mush_block");
        Block stem = block("mush_block_stem");
        level.setBlockAndUpdate(abs, mush.defaultBlockState());
        level.setBlockAndUpdate(abs.offset(4, 7, 4), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(abs.offset(5, 7, 5), Blocks.STONE.defaultBlockState());
        BlockState mushState = level.getBlockState(abs);
        ((BonemealableBlock) mush).performBonemeal(level, RandomSource.create(7), abs, mushState);
        int[] radii = {1, -1, -1, 1, -1, 2, 4, 4, 4, 3, 1};
        for (int y = 0; y < radii.length; y++) {
            int r = radii[y];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    Block expected = (x == 0 && z == 0 && y < 8) ? stem : cap;
                    h.assertTrue(level.getBlockState(abs.offset(x, y, z)).is(expected), "huge mushroom layer " + y + " at " + x + "," + z);
                }
            }
        }
        h.assertTrue(level.getBlockState(abs.offset(1, 1, 0)).isAir() && level.getBlockState(abs.offset(1, 4, 0)).isAir(), "huge mushroom gaps");
        h.assertTrue(level.getBlockState(abs.offset(5, 7, 5)).is(Blocks.STONE), "huge mushroom outside radius untouched");
        h.assertTrue(cap.getCloneItemStack(level, abs, cap.defaultBlockState()).is(mush.asItem())
                && stem.getCloneItemStack(level, abs, stem.defaultBlockState()).is(mush.asItem()), "pick block returns mush");
        h.assertTrue(oneDrop(drops(h, cap.defaultBlockState(), abs, silkPick()), cap.asItem()), "cap silk drop");
        h.assertTrue(oneDrop(drops(h, stem.defaultBlockState(), abs, silkPick()), stem.asItem()), "stem silk drop");
        int zero = 0, one = 0, two = 0, other = 0;
        ItemStack tool = new ItemStack(Items.WOODEN_PICKAXE);
        for (int i = 0; i < 600; i++) {
            List<ItemStack> result = drops(h, cap.defaultBlockState(), abs, tool);
            if (result.isEmpty()) zero++;
            else if (result.size() == 1 && result.get(0).is(mush.asItem()) && result.get(0).getCount() == 1) one++;
            else if (result.size() == 1 && result.get(0).is(mush.asItem()) && result.get(0).getCount() == 2) two++;
            else other++;
        }
        h.assertTrue(other == 0 && zero >= 400 && zero <= 560 && one >= 20 && two >= 20, "cap drop distribution " + zero + "/" + one + "/" + two);
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void mushSpreadTransposition(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // The original transposes Y/Z of the absolute position; use a fixed location whose
        // Z coordinate is a valid build height so the test does not depend on this test's
        // structure grid row (z can exceed the build height in the GameTest world).
        BlockPos abs = new BlockPos(120002, -50, 200);
        Block mush = block("mush");
        // Original BlockMush transposes Y/Z for the spread candidate box: origin=(x,z,y).
        BlockPos transposed = new BlockPos(abs.getX(), abs.getZ(), abs.getY());
        BlockPos invalid = transposed.offset(2, 0, 0);
        level.setBlockAndUpdate(transposed, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(invalid, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(invalid.below(), Blocks.STONE.defaultBlockState());
        Block waste = DecoRegistration.WASTE_EARTH.get();
        level.setBlockAndUpdate(transposed.below(), waste.defaultBlockState());
        level.setBlockAndUpdate(abs.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(abs, mush.defaultBlockState());
        RandomSource scripted = new ScriptedRandom(new int[]{0,
                4, 0, 0, 2, 4, 0, 0, 2, 4, 0, 0, 2, 4, 0, 0, 2,
                2, 0, 0, 2});
        level.getBlockState(abs).randomTick(level, abs, scripted);
        h.assertTrue(level.getBlockState(transposed).is(mush), "mush spread uses original transposed candidate coordinates");
        level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(abs.below(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(transposed, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(transposed.below(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(invalid, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(invalid.below(), Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    private static final class ScriptedRandom implements RandomSource {
        private final int[] values;
        private int index;

        ScriptedRandom(int[] values) { this.values = values; }

        @Override public int nextInt(int bound) {
            if (index >= values.length) throw new IllegalStateException("ScriptedRandom exhausted");
            return values[index++];
        }
        @Override public RandomSource fork() { return this; }
        @Override public net.minecraft.world.level.levelgen.PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return nextInt(Integer.MAX_VALUE); }
        @Override public long nextLong() { return 0L; }
        @Override public boolean nextBoolean() { return false; }
        @Override public float nextFloat() { return 0F; }
        @Override public double nextDouble() { return 0D; }
        @Override public double nextGaussian() { return 0D; }
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void recipesTagsAndMachines(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, id("plants2_mineable"));
        for (String name : ALL) h.assertTrue(block(name).defaultBlockState().is(tag), name + " mineable tag");
        for (String name : ALL) {
            LootTable table = level.getServer().getLootData().getLootTable(new ResourceLocation(HbmPort.MOD_ID, "blocks/" + name));
            h.assertTrue(table != LootTable.EMPTY, name + " loot table");
        }
        shapeless(h, "plants2_string", "minecraft:string", 3, "plant_flower_weed");
        shapeless(h, "plants2_biomass", "hbm:biomass", 4, "plant_flower_weed", "plant_flower_weed", "plant_flower_weed",
                "plant_flower_weed", "plant_flower_weed", "plant_flower_weed");
        shapeless(h, "plants2_powder_poison", "hbm:powder_poison", 1, "plant_flower_nightshade");
        shapeless(h, "plants2_syringe_metal_stimpak", "hbm:syringe_metal_stimpak", 1,
                "hbm:syringe_metal_empty", "minecraft:carrot", "plant_flower");
        shapeless(h, "plants2_pill_herbal", "hbm:pill_herbal", 1,
                "hbm:powder_coal", "minecraft:poisonous_potato", "minecraft:nether_wart", "plant_flower");
        shapeless(h, "plants2_plant_item_rope", "hbm:plant_item_rope", 1,
                "minecraft:string", "minecraft:string", "minecraft:string");
        shapeless(h, "plants2_glowing_stew", "hbm:glowing_stew", 1, "minecraft:bowl", "hbm:mush", "hbm:mush");
        shaped(h, "plants2_hemp_rope", "hbm:plant_item_rope", 4, new String[]{"W", "W", "W"},
                Map.of('W', "plant_flower_weed"));
        shaped(h, "plants2_lead", "minecraft:lead", 4, new String[]{"RSR"},
                Map.of('R', "hbm:plant_item_rope", 'S', "minecraft:slime_ball"));
        shaped(h, "plants2_saddle", "minecraft:saddle", 1, new String[]{"LLL", "LRL", " S "},
                Map.of('L', "minecraft:leather", 'R', "hbm:plant_item_rope", 'S', "hbm:ingot_steel"));
        Recipe<?> smelt = level.getRecipeManager().byKey(id("plants2_tobacco")).orElseThrow();
        h.assertTrue(smelt instanceof SmeltingRecipe cooking && cooking.getIngredients().size() == 1
                && cooking.getIngredients().get(0).test(new ItemStack(block("plant_flower_tobacco")))
                && cooking.getResultItem(level.registryAccess()).is(item("plant_item"))
                && Math.abs(cooking.getExperience() - 0.1F) < 1.0E-6F && cooking.getCookingTime() == 200, "tobacco smelting");
        var weedRecipe = level.getRecipeManager().byKey(id("liquefactor/plant_flower_weed")).orElseThrow();
        var cd0Recipe = level.getRecipeManager().byKey(id("liquefactor/plant_flower_cd0")).orElseThrow();
        h.assertTrue(weedRecipe instanceof com.hbm.port.machine.oil.LiquefactionRecipe weed && weed.fluid() == HbmFluids.ETHANOL
                && weed.amount() == 100 && weed.input().test(new ItemStack(item("plant_flower_weed"))), "liquefactor weed");
        h.assertTrue(cd0Recipe instanceof com.hbm.port.machine.oil.LiquefactionRecipe cd0 && cd0.fluid() == HbmFluids.ETHANOL
                && cd0.amount() == 50 && cd0.input().test(new ItemStack(item("plant_flower_cd0"))), "liquefactor cd0");
        h.assertTrue(outgasser("minecraft:brown_mushroom", "hbm:mush") && outgasser("minecraft:red_mushroom", "hbm:mush")
                && outgasser("minecraft:mushroom_stew", "hbm:glowing_stew"), "outgasser mushroom recipes");
        Recipe<?> crystal = level.getRecipeManager().byKey(id("crystallizer/mustardwillow_to_cadmium")).orElseThrow();
        h.assertTrue(crystal instanceof CrystallizerRecipe c && c.input().test(new ItemStack(item("plant_item_mustardwillow")))
                && c.output().is(item("powder_cadmium")) && c.output().getCount() == 100 && c.acid() == HbmFluids.RADIOSOLVENT
                && c.acidAmount() == 250 && c.duration() == 100 && c.itemAmount() == 10
                && Float.compare(c.productivity(), 0F) == 0, "crystallizer willow");
        h.succeed();
    }

    private static boolean outgasser(String input, String output) {
        RbmkOutgasserRecipes.Recipe recipe = RbmkOutgasserRecipes.getOutput(stack(input));
        return recipe != null && recipe.solidOutput().is(item(output)) && recipe.solidOutput().getCount() == 1;
    }

    private static TransientCraftingContainer grid(GameTestHelper h) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }

    private static void shapeless(GameTestHelper h, String name, String result, int count, String... inputs) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        h.assertTrue(recipe instanceof CraftingRecipe, name + " type");
        TransientCraftingContainer grid = grid(h);
        for (int i = 0; i < inputs.length; i++) grid.setItem(i, stack(inputs[i]));
        h.assertTrue(((CraftingRecipe) recipe).matches(grid, h.getLevel()), name + " matches");
        ItemStack out = ((CraftingRecipe) recipe).assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(out.is(stack(result).getItem()) && out.getCount() == count, name + " result");
    }

    private static void shaped(GameTestHelper h, String name, String result, int count, String[] pattern, Map<Character, String> keys) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        h.assertTrue(recipe instanceof CraftingRecipe, name + " type");
        TransientCraftingContainer grid = grid(h);
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char c = pattern[row].charAt(col);
                if (c != ' ') grid.setItem(row * 3 + col, stack(keys.get(c)));
            }
        }
        h.assertTrue(((CraftingRecipe) recipe).matches(grid, h.getLevel()), name + " matches");
        ItemStack out = ((CraftingRecipe) recipe).assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(out.is(stack(result).getItem()) && out.getCount() == count, name + " result");
    }

    @GameTest(template = "empty", batch = "plants2")
    public static void assetsAndLangFragments(GameTestHelper h) throws IOException {
        for (String name : ALL) {
            JsonObject variants = resourceJson(h, "blockstates/" + name + ".json").getAsJsonObject("variants");
            h.assertTrue(variants != null && variants.size() > 0, name + " blockstate");
            for (JsonElement element : variants.asMap().values()) checkModel(h, element.getAsJsonObject().get("model").getAsString());
            checkModel(h, "hbm:item/" + name);
        }
        for (String name : PLANT_ITEMS) checkModel(h, "hbm:item/" + name);
        Path root = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
        Set<String> keys = new LinkedHashSet<>(List.of("block.hbm.plant_dead", "block.hbm.plant_dead_grass", "block.hbm.plant_dead_flower",
                "block.hbm.plant_dead_bigflower", "block.hbm.plant_dead_fern", "block.hbm.plant_flower", "block.hbm.plant_flower_tobacco",
                "block.hbm.plant_flower_nightshade", "block.hbm.plant_flower_weed", "block.hbm.plant_flower_cd0", "block.hbm.plant_flower_cd1",
                "block.hbm.plant_tall", "block.hbm.plant_tall_cd2", "block.hbm.plant_tall_cd3", "block.hbm.plant_tall_cd4",
                "item.hbm.plant_item", "item.hbm.plant_item_rope", "item.hbm.plant_item_mustardwillow",
                "block.hbm.mush", "block.hbm.mush_block", "block.hbm.mush_block_stem", "block.hbm.plant_reeds", "block.hbm.vine_phosphor"));
        Map<String, String> english = Map.ofEntries(
                Map.entry("block.hbm.plant_dead", "Dead Plant"), Map.entry("block.hbm.plant_flower", "Foxglove"),
                Map.entry("block.hbm.plant_flower_tobacco", "Tobacco Plant"), Map.entry("block.hbm.plant_flower_nightshade", "Deadly Nightshade"),
                Map.entry("block.hbm.plant_flower_weed", "Hemp"), Map.entry("block.hbm.plant_flower_cd0", "Mustard Willow"),
                Map.entry("block.hbm.plant_flower_cd1", "Mustard Willow"), Map.entry("block.hbm.plant_tall", "Hemp"),
                Map.entry("block.hbm.plant_tall_cd2", "Mustard Willow"), Map.entry("block.hbm.plant_tall_cd3", "Mustard Willow"),
                Map.entry("block.hbm.plant_tall_cd4", "Mustard Willow (Mature)"), Map.entry("item.hbm.plant_item", "Tobacco"),
                Map.entry("item.hbm.plant_item_rope", "Rope"), Map.entry("item.hbm.plant_item_mustardwillow", "Mustard Willow Leaf"),
                Map.entry("block.hbm.mush", "Glowing Mushroom"), Map.entry("block.hbm.mush_block", "Glowing Mushroom"),
                Map.entry("block.hbm.mush_block_stem", "Glowing Mushroom"), Map.entry("block.hbm.plant_reeds", "Reeds"),
                Map.entry("block.hbm.vine_phosphor", "Phosphor Vines"));
        for (String code : List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn")) {
            Path file = root.resolve("merge/plants2/lang_" + code + ".json");
            h.assertTrue(Files.isRegularFile(file), code + " lang file");
            JsonObject lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            h.assertTrue(lang.keySet().equals(keys), code + " lang keys");
            for (String key : keys) h.assertTrue(!lang.get(key).getAsString().isBlank(), code + " blank " + key);
            if (code.equals("en_us")) {
                for (Map.Entry<String, String> entry : english.entrySet()) {
                    h.assertTrue(entry.getValue().equals(lang.get(entry.getKey()).getAsString()), "en_us " + entry.getKey());
                }
                for (String key : List.of("block.hbm.plant_dead_grass", "block.hbm.plant_dead_flower", "block.hbm.plant_dead_bigflower",
                        "block.hbm.plant_dead_fern")) {
                    h.assertTrue("Dead Plant".equals(lang.get(key).getAsString()), "en_us " + key);
                }
            }
        }
        h.succeed();
    }

    private static JsonObject resourceJson(GameTestHelper h, String path) throws IOException {
        try (InputStream stream = PlantsGameTests.class.getResourceAsStream("/assets/hbm/" + path)) {
            h.assertTrue(stream != null, "missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void checkModel(GameTestHelper h, String model) throws IOException {
        h.assertTrue(model.startsWith("hbm:"), "model namespace " + model);
        JsonObject data = resourceJson(h, "models/" + model.substring(4) + ".json");
        if (data.has("parent")) {
            String parent = data.get("parent").getAsString();
            if (parent.startsWith("hbm:")) checkModel(h, parent);
        }
        if (data.has("textures")) {
            JsonObject textures = data.getAsJsonObject("textures");
            h.assertTrue(textures.size() > 0, model + " textures");
            for (JsonElement value : textures.asMap().values()) {
                String texture = value.getAsString();
                if (texture.startsWith("hbm:")) {
                    h.assertTrue(PlantsGameTests.class.getResource("/assets/hbm/textures/" + texture.substring(4) + ".png") != null,
                            model + " missing texture " + texture);
                }
            }
        } else {
            h.assertTrue(data.has("parent"), model + " textures or parent");
        }
    }
}
