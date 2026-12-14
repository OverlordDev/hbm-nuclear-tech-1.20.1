package com.hbm.port.block.matblocks2;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardBlock;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MatBlocks2GameTests {
    private static final List<String> ALL = List.of("lithium", "magnetized_tungsten", "polymer", "red_phosphorus",
            "rubber", "schrabidate", "schrabidium", "schrabidium_cluster", "schrabidium_fuel", "schraranium",
            "solinium", "starmetal", "tcalloy", "tritium", "white_phosphorus", "yellowcake");
    private static final List<String> PILLARS = List.of("schrabidium_cluster", "tritium");
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static Block block(String name) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, "block_" + name));
    }

    @GameTest(template = "empty")
    public static void mat2Registration(GameTestHelper h) {
        for (String name : ALL) {
            Block b = block(name);
            var id = new ResourceLocation(HbmPort.MOD_ID, "block_" + name);
            if (b == null || b == Blocks.AIR || !(ForgeRegistries.ITEMS.getValue(id) instanceof BlockItem item)
                    || item.getBlock() != b || b.asItem() != item) h.fail(name + " registration");
            boolean rare = List.of("schrabidate", "schrabidium_cluster", "schrabidium_fuel", "schraranium", "solinium").contains(name);
            if (new ItemStack(b).getRarity() != (rare ? Rarity.RARE : Rarity.COMMON)) h.fail(name + " rarity");
        }
        h.succeed();
    }

    private static void check(GameTestHelper h, String name, float hardness, float resistance, SoundType sound) {
        BlockState state = block(name).defaultBlockState();
        if (state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) != hardness
                || state.getBlock().getExplosionResistance() != resistance || state.getSoundType() != sound
                || state.getLightEmission() != 0) h.fail(name + " physical properties");
    }

    @GameTest(template = "empty")
    public static void mat2Metals(GameTestHelper h) {
        check(h, "lithium", 5, 10, SoundType.METAL);
        check(h, "magnetized_tungsten", 5, 75, SoundType.METAL);
        check(h, "starmetal", 5, 400, SoundType.METAL);
        check(h, "tcalloy", 5, 70, SoundType.METAL);
        check(h, "schraranium", 5, 250, SoundType.METAL);
        for (String n : List.of("schrabidate", "schrabidium", "schrabidium_fuel", "solinium")) check(h, n, 5, 600, SoundType.METAL);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2Nonmetals(GameTestHelper h) {
        check(h, "polymer", 3, 10, SoundType.STONE);
        check(h, "rubber", 3, 15, SoundType.STONE);
        check(h, "white_phosphorus", 5, 10, SoundType.STONE);
        check(h, "red_phosphorus", 5, 10, SoundType.SAND);
        check(h, "yellowcake", 5, 10, SoundType.SAND);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2Pillars(GameTestHelper h) {
        check(h, "schrabidium_cluster", 5, 60000, SoundType.STONE);
        check(h, "tritium", 3, 2, SoundType.GLASS);
        for (String name : PILLARS) {
            BlockState s = block(name).defaultBlockState();
            if (!(s.getBlock() instanceof RotatedPillarBlock) || s.getValue(BlockStateProperties.AXIS) != Direction.Axis.Y
                    || s.getBlock().getStateDefinition().getPossibleStates().size() != 3) h.fail(name + " axis");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2BeaconAndHarvest(GameTestHelper h) {
        for (String name : ALL) {
            BlockState s = block(name).defaultBlockState();
            boolean sand = name.equals("red_phosphorus") || name.equals("yellowcake");
            boolean pick = !sand && !name.equals("tritium");
            if (s.is(BlockTags.BEACON_BASE_BLOCKS) == PILLARS.contains(name) || s.requiresCorrectToolForDrops() != pick
                    || s.is(BlockTags.MINEABLE_WITH_PICKAXE) != pick || s.is(BlockTags.MINEABLE_WITH_SHOVEL) != sand) h.fail(name + " tags");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2Radiation(GameTestHelper h) {
        for (String name : ALL) {
            float expected = switch (name) {
                case "schraranium", "schrabidate" -> 15F;
                case "schrabidium" -> 150F;
                case "solinium" -> 175F;
                case "schrabidium_fuel" -> 58.5F;
                case "yellowcake" -> 10.5F;
                default -> 0F;
            };
            Block b = block(name);
            if (HazardRegistry.getRadiation(new ItemStack(b)) != expected) h.fail(name + " radiation");
            if ((expected > 0 && !name.equals("yellowcake")) || name.equals("white_phosphorus")) {
                if (!(b instanceof HazardBlock hazard) || hazard.getRadiation() != expected * 0.1F) h.fail(name + " emission");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2CarriedHazards(GameTestHelper h) {
        for (String name : List.of("schraranium", "schrabidate", "schrabidium", "solinium", "schrabidium_fuel", "white_phosphorus")) {
            var player = h.makeMockPlayer();
            ItemStack stack = new ItemStack(block(name));
            stack.getItem().inventoryTick(stack, h.getLevel(), player, 0, false);
            if (name.equals("white_phosphorus")) {
                if (player.getRemainingFireTicks() != 1000) h.fail("White phosphorus heat");
            } else {
                var effect = player.getEffect(MobEffects.BLINDNESS);
                if (effect == null || effect.getDuration() != (name.equals("schrabidium_fuel") ? 50 : 500)) h.fail(name + " blinding");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2Falling(GameTestHelper h) {
        h.setBlock(POS.below(), Blocks.AIR);
        h.setBlock(POS.east().below(), Blocks.AIR);
        h.setBlock(POS, block("red_phosphorus"));
        h.setBlock(POS.east(), block("yellowcake"));
        h.runAfterDelay(5, () -> {
            h.assertBlockPresent(Blocks.AIR, POS);
            h.assertBlockPresent(block("yellowcake"), POS.east());
        });
        h.runAfterDelay(23, () -> {
            h.assertBlockPresent(Blocks.AIR, POS.east());
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void mat2Lithium(GameTestHelper h) {
        Vec3 center = Vec3.atCenterOf(h.absolutePos(POS));
        var observer = new Object() {
            int count;

            @SubscribeEvent
            public void intercept(ExplosionEvent.Start event) {
                if (event.getLevel() == h.getLevel() && event.getExplosion().getPosition().equals(center)) {
                    count++;
                    event.setCanceled(true);
                }
            }
        };
        MinecraftForge.EVENT_BUS.register(observer);
        try {
            h.setBlock(POS, block("lithium"));
            h.assertBlockPresent(block("lithium"), POS);
            h.setBlock(POS.east(), Blocks.WATER);
            h.assertBlockPresent(Blocks.AIR, POS);
            h.setBlock(POS, block("lithium"));
            h.assertBlockPresent(Blocks.AIR, POS);
            if (observer.count != 2) h.fail("Expected both water contact events");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(observer);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mat2Recipes(GameTestHelper h) {
        int count = 0;
        for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes()) {
            if (!recipe.getId().toString().startsWith("hbm:matblocks2/")) continue;
            count++;
            boolean pack = recipe.getId().getPath().endsWith("_pack");
            if (recipe.getIngredients().size() != (pack ? 9 : 1)
                    || recipe.getResultItem(h.getLevel().registryAccess()).getCount() != (pack ? 1 : 9)) h.fail(recipe.getId().toString());
        }
        if (count != 24) h.fail("Expected 24 material recipes, got " + count);
        h.succeed();
    }
}
