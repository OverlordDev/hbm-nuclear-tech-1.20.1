package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.OverlayType;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnvilGameTests {
    @GameTest(template = "empty")
    public static void anvilBlocksAndTiers(GameTestHelper helper) {
        checkAnvil(helper, AnvilRegistration.ANVIL_IRON.get(), 1, "anvil_iron");
        checkAnvil(helper, AnvilRegistration.ANVIL_LEAD.get(), 1, "anvil_lead");
        checkAnvil(helper, AnvilRegistration.ANVIL_STEEL.get(), 2, "anvil_steel");

        BlockState north = AnvilRegistration.ANVIL_IRON.get().defaultBlockState().setValue(AnvilBlock.FACING, Direction.NORTH);
        BlockState south = north.setValue(AnvilBlock.FACING, Direction.SOUTH);
        BlockState east = north.setValue(AnvilBlock.FACING, Direction.EAST);
        BlockState west = north.setValue(AnvilBlock.FACING, Direction.WEST);
        AABB ns = new AABB(0.0D, 0.0D, 0.25D, 1.0D, 0.75D, 0.75D);
        AABB ew = new AABB(0.25D, 0.0D, 0.0D, 0.75D, 0.75D, 1.0D);

        if (!shape(helper, north).equals(ns) || !shape(helper, south).equals(ns)
                || !shape(helper, east).equals(ew) || !shape(helper, west).equals(ew)) {
            helper.fail("Anvil collision shape does not match the original metadata map");
            return;
        }

        if (!(AnvilRegistration.ANVIL_IRON.get() instanceof FallingBlock)) {
            helper.fail("Anvil must use falling-block behavior");
            return;
        }
        helper.succeed();
    }

    private static void checkAnvil(GameTestHelper helper, net.minecraft.world.level.block.Block block, int tier, String name) {
        if (!(block instanceof AnvilBlock anvil) || anvil.tier() != tier) {
            helper.fail("Wrong anvil tier for " + name);
        }
        if (block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 5.0F
                || block.getExplosionResistance() != 100.0F
                || block.getSoundType(block.defaultBlockState()) != SoundType.ANVIL) {
            helper.fail("Wrong anvil hardness, resistance or step sound for " + name);
        }
    }

    private static AABB shape(GameTestHelper helper, BlockState state) {
        return AnvilRegistration.ANVIL_IRON.get().getShape(state, helper.getLevel(), BlockPos.ZERO, CollisionContext.empty()).bounds();
    }

    @GameTest(template = "empty")
    public static void anvilMenuLayoutAndTierSync(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        AnvilMenu menu = new AnvilMenu(0, player.getInventory(), 2);

        if (menu.tier != 2 || menu.slots.size() != 39) {
            helper.fail("Anvil menu tier or slot count is wrong");
            return;
        }
        checkSlot(helper, menu, 0, 17, 27, "left input");
        checkSlot(helper, menu, 1, 53, 27, "right input");
        checkSlot(helper, menu, 2, 89, 27, "output");
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                checkSlot(helper, menu, 3 + col + row * 9, 8 + col * 18, 140 + row * 18, "inventory");
            }
        }
        for (int col = 0; col < 9; col++) {
            checkSlot(helper, menu, 30 + col, 8 + col * 18, 198, "hotbar");
        }

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(2);
            AnvilMenu synced = new AnvilMenu(0, player.getInventory(), buffer);
            if (synced.tier != 2) {
                helper.fail("Anvil tier did not survive menu-open serialization");
                return;
            }
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    private static void checkSlot(GameTestHelper helper, AnvilMenu menu, int index, int x, int y, String name) {
        if (menu.getSlot(index).x != x || menu.getSlot(index).y != y) {
            helper.fail("Wrong slot position for " + name + " at index " + index);
        }
    }

    @GameTest(template = "empty")
    public static void castingMoldsComeFromTheAnvil(GameTestHelper helper) {
        var base = new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation("hbm", "mold_base")));
        var castPlate = new net.minecraft.world.item.ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation("hbm", "plate_cast_iron")));
        AnvilSmithingRecipe plate = null;
        for (AnvilSmithingRecipe recipe : AnvilRecipes.getSmithing()) {
            if (recipe.matches(castPlate, base)) { plate = recipe; break; }
        }
        if (plate == null || plate.getSimpleOutput().getDamageValue() != 19
                || !plate.getSimpleOutput().is(com.hbm.port.machine.foundry.FoundryRegistration.MOLD)) {
            helper.fail("A cast plate and a mold blank do not make the cast plate mold");
            return;
        }
        if (plate.amountConsumed(0, false) != 0 || plate.amountConsumed(1, false) != 1) {
            helper.fail("The sample must stay and the blank must be used up");
            return;
        }
        var nine = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 9);
        int found = -1;
        for (AnvilSmithingRecipe recipe : AnvilRecipes.getSmithing()) {
            if (recipe.matches(nine, base)) { found = recipe.getSimpleOutput().getDamageValue(); break; }
        }
        if (found != 10) {
            helper.fail("Nine ingots should make the ingots basin mold (10), got " + found);
            return;
        }
        var shell = AnvilRecipes.getConstruction().stream().filter(recipe -> recipe.getDisplay().is(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        new net.minecraft.resources.ResourceLocation("hbm", "shell_steel")))).findFirst();
        if (shell.isEmpty()) {
            helper.fail("No anvil recipe makes a steel shell");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilSmithingMatchesAndConsumes(GameTestHelper helper) {
        List<AnvilSmithingRecipe> smithing = AnvilRecipes.getSmithing();
        if (smithing.size() != 41) {
            helper.fail("Expected the 18 anvil upgrades plus wings_murk, 3 meteorite hot-smithing rows, flask_infusion, 13 casting molds and 5 decorated cobalt tools");
            return;
        }

        AnvilSmithingRecipe recipe = smithing.get(0);
        ItemStack ironAnvil = new ItemStack(AnvilRegistration.ANVIL_IRON.get());
        ItemStack steel = new ItemStack(HbmPort.INGOT_STEEL.get(), 10);

        if (recipe.tier != 1 || !recipe.matches(ironAnvil, steel) || recipe.matches(steel, ironAnvil)
                || !recipe.getOutput(ironAnvil, steel).is(AnvilRegistration.ANVIL_STEEL_ITEM.get())
                || recipe.amountConsumed(0, false) != 1 || recipe.amountConsumed(1, false) != 10) {
            helper.fail("Steel anvil smithing recipe does not match the original definition");
            return;
        }

        Player player = helper.makeMockPlayer();
        AnvilMenu menu = new AnvilMenu(0, player.getInventory(), 1);
        menu.getSlot(0).set(ironAnvil.copy());
        menu.getSlot(1).set(steel.copy());
        if (!menu.getSlot(2).getItem().is(AnvilRegistration.ANVIL_STEEL_ITEM.get())) {
            helper.fail("Anvil menu did not compute the smithing output");
            return;
        }
        menu.consumeSmithing();
        if (!menu.getSlot(0).getItem().isEmpty() || !menu.getSlot(1).getItem().isEmpty()) {
            helper.fail("Smithing did not consume one anvil and ten steel ingots");
            return;
        }

        // The same inputs must not produce anything on a tier-0 (invalid) anvil.
        AnvilMenu tooLow = new AnvilMenu(0, player.getInventory(), 0);
        tooLow.getSlot(0).set(ironAnvil.copy());
        tooLow.getSlot(1).set(steel.copy());
        if (!tooLow.getSlot(2).getItem().isEmpty()) {
            helper.fail("Smithing output ignored the anvil tier");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilConstructionCraftsBlastFurnace(GameTestHelper helper) {
        int index = findConstruction(recipe -> recipe.getDisplay().is(HbmPort.BLAST_FURNACE_ITEM.get()));
        if (index < 0) {
            helper.fail("Blast furnace construction recipe is missing");
            return;
        }
        AnvilConstructionRecipe recipe = AnvilRecipes.getConstruction().get(index);
        if (recipe.tierLower != 1 || recipe.getOverlay() != OverlayType.CONSTRUCTION
                || AnvilCrafting.countFor(recipe, 1) != 64) {
            helper.fail("Blast furnace construction recipe tier, overlay or shift count is wrong");
            return;
        }

        Player player = helper.makeMockPlayer();
        player.getInventory().add(new ItemStack(Items.STONE_BRICKS, 4));
        player.getInventory().add(new ItemStack(HbmPort.INGOT_FIREBRICK.get(), 32));
        player.getInventory().add(new ItemStack(HbmPort.PLATE_COPPER.get(), 8));

        if (!AnvilCrafting.craft(player, 1, index, 0)) {
            helper.fail("Blast furnace construction craft failed with all ingredients present");
            return;
        }
        if (count(player, Items.STONE_BRICKS) != 0 || count(player, HbmPort.INGOT_FIREBRICK.get()) != 0
                || count(player, HbmPort.PLATE_COPPER.get()) != 0
                || count(player, HbmPort.BLAST_FURNACE_ITEM.get()) != 1) {
            helper.fail("Blast furnace construction did not consume or output the original amounts");
            return;
        }

        Player missing = helper.makeMockPlayer();
        missing.getInventory().add(new ItemStack(Items.STONE_BRICKS, 4));
        if (AnvilCrafting.craft(missing, 1, index, 0) || count(missing, Items.STONE_BRICKS) != 4) {
            helper.fail("Construction craft succeeded or consumed items with missing ingredients");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilConstructionRejectsForbiddenTier(GameTestHelper helper) {
        int stamp = findConstruction(recipe -> recipe.getDisplay().is(HbmStamps.STAMP_STEEL_PLATE.get()));
        if (stamp < 0) {
            helper.fail("Steel plate stamp construction recipe is missing");
            return;
        }
        if (AnvilRecipes.getConstruction().get(stamp).tierLower != 2
                || AnvilRecipes.getConstruction().get(stamp).getOverlay() != OverlayType.SMITHING) {
            helper.fail("Steel plate stamp recipe must be tier 2 smithing");
            return;
        }

        Player player = helper.makeMockPlayer();
        player.getInventory().add(new ItemStack(HbmStamps.STAMP_STEEL_FLAT.get()));
        if (AnvilCrafting.craft(player, 1, stamp, 0)) {
            helper.fail("Tier 1 anvil accepted a tier 2 construction recipe");
            return;
        }
        if (count(player, HbmStamps.STAMP_STEEL_FLAT.get()) != 1) {
            helper.fail("Forbidden-tier craft consumed the input");
            return;
        }

        if (!AnvilCrafting.craft(player, 2, stamp, 0)
                || count(player, HbmStamps.STAMP_STEEL_FLAT.get()) != 0
                || count(player, HbmStamps.STAMP_STEEL_PLATE.get()) != 1) {
            helper.fail("Tier 2 anvil did not perform the steel plate stamp conversion");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilCraftingRecipesExist(GameTestHelper helper) {
        checkCraftingRecipe(helper, "anvil_iron", Items.IRON_INGOT, Items.IRON_BLOCK, AnvilRegistration.ANVIL_IRON_ITEM.get());
        checkCraftingRecipe(helper, "anvil_lead", HbmPort.INGOT_LEAD.get(), HbmPort.BLOCK_LEAD.get().asItem(), AnvilRegistration.ANVIL_LEAD_ITEM.get());
        helper.succeed();
    }

    private static void checkCraftingRecipe(GameTestHelper helper, String name, Item ingot, Item block, Item result) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < 3; i++) grid.setItem(i, new ItemStack(ingot));
        grid.setItem(4, new ItemStack(block));
        for (int i = 6; i < 9; i++) grid.setItem(i, new ItemStack(ingot));

        var recipe = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", name)).orElseThrow(() -> new IllegalStateException("Missing recipe " + name));
        if (!recipe.matches(grid, helper.getLevel())
                || !recipe.assemble(grid, helper.getLevel().registryAccess()).is(result)) {
            helper.fail("Incorrect anvil crafting recipe: " + name);
        }
    }

    @FunctionalInterface
    private interface RecipeFilter {
        boolean test(AnvilConstructionRecipe recipe);
    }

    private static int findConstruction(RecipeFilter filter) {
        List<AnvilConstructionRecipe> recipes = AnvilRecipes.getConstruction();
        for (int i = 0; i < recipes.size(); i++) {
            if (filter.test(recipes.get(i))) return i;
        }
        return -1;
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }
}
