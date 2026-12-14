package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnvilTiersGameTests {
    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
    }

    private static void check(GameTestHelper helper, String id, int tier, String material) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
        if (!(block instanceof AnvilBlock anvil) || anvil.tier() != tier
                || !(item(id) instanceof AnvilItem) || block.asItem() != item(id)) {
            helper.fail("Wrong registration or tier for " + id);
            return;
        }
        var state = block.defaultBlockState();
        var level = helper.getLevel();
        if (state.hasBlockEntity() || state.getMapColor(level, BlockPos.ZERO) != MapColor.METAL
                || state.getDestroySpeed(level, BlockPos.ZERO) != 5 || block.getExplosionResistance() != 100
                || block.getSoundType(state) != SoundType.ANVIL || !state.requiresCorrectToolForDrops()
                || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) helper.fail("Wrong block properties for " + id);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var placed = state.setValue(AnvilBlock.FACING, facing);
            AABB bounds = facing.getAxis() == Direction.Axis.Z ? new AABB(0, 0, .25, 1, .75, .75)
                    : new AABB(.25, 0, 0, .75, .75, 1);
            if (!placed.getCollisionShape(level, BlockPos.ZERO).bounds().equals(bounds)
                    || !placed.getShape(level, BlockPos.ZERO).bounds().equals(bounds)) helper.fail(id + " " + facing);
        }
        for (String output : new String[]{"plate_steel", "wire_fine_copper"}) {
            int required = output.equals("plate_steel") ? 3 : 4;
            boolean available = AnvilRecipes.getConstruction().stream().anyMatch(recipe -> recipe.tierLower == required
                    && recipe.output.get(0).stack.is(item(output)) && recipe.isTierValid(anvil.tier()));
            if (available != (tier >= required)) helper.fail(id + " incorrect access to " + output);
        }
        var menu = new AnvilMenu(0, helper.makeMockPlayer().getInventory(), 1);
        if (material.equals("murky")) {
            var grid = new TransientCraftingContainer(menu, 3, 3);
            for (int i = 0; i < 9; i++) grid.setItem(i, new ItemStack(item(i == 4 ? "anvil_steel" : "undefined")));
            var recipe = (CraftingRecipe) level.getRecipeManager().byKey(new ResourceLocation("hbm", id)).orElseThrow();
            if (!recipe.matches(grid, level) || !recipe.assemble(grid, level.registryAccess()).is(block.asItem())) {
                helper.fail("Murky crafting recipe failed");
            }
            grid.setItem(0, ItemStack.EMPTY);
            if (recipe.matches(grid, level)) helper.fail("Missing undefined ingredient accepted");
        } else {
            for (String base : new String[]{"anvil_iron", "anvil_lead"}) {
                menu.getSlot(0).set(new ItemStack(item(base)));
                menu.getSlot(1).set(new ItemStack(item("ingot_" + material), 9));
                if (menu.getSlot(2).hasItem()) helper.fail(id + " accepted nine ingots");
                menu.getSlot(1).set(new ItemStack(item("ingot_" + material), 10));
                var result = menu.getSlot(2).getItem();
                if (!result.is(block.asItem()) || result.getCount() != 1) helper.fail(base + " upgrade to " + id);
                menu.consumeSmithing();
                if (menu.getSlot(0).hasItem() || menu.getSlot(1).hasItem()) helper.fail(id + " incorrect consumption");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilDesh(GameTestHelper helper) {
        check(helper, "anvil_desh", 3, "desh");
    }

    @GameTest(template = "empty")
    public static void anvilSaturnite(GameTestHelper helper) {
        check(helper, "anvil_saturnite", 5, "saturnite");
    }

    @GameTest(template = "empty")
    public static void anvilFerrouranium(GameTestHelper helper) {
        check(helper, "anvil_ferrouranium", 4, "ferrouranium");
    }

    @GameTest(template = "empty")
    public static void anvilBismuthBronze(GameTestHelper helper) {
        check(helper, "anvil_bismuth_bronze", 5, "bismuth_bronze");
    }

    @GameTest(template = "empty")
    public static void anvilArsenicBronze(GameTestHelper helper) {
        check(helper, "anvil_arsenic_bronze", 5, "arsenic_bronze");
    }

    @GameTest(template = "empty")
    public static void anvilSchrabidate(GameTestHelper helper) {
        check(helper, "anvil_schrabidate", 6, "schrabidate");
    }

    @GameTest(template = "empty")
    public static void anvilDnt(GameTestHelper helper) {
        check(helper, "anvil_dnt", 7, "dineutronium");
    }

    @GameTest(template = "empty")
    public static void anvilOsmiridium(GameTestHelper helper) {
        check(helper, "anvil_osmiridium", 8, "osmiridium");
    }

    @GameTest(template = "empty")
    public static void anvilMurky(GameTestHelper helper) {
        check(helper, "anvil_murky", 1916169, "murky");
    }
}
