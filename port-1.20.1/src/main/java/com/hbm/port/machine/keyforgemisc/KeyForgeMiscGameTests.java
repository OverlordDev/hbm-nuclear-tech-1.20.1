package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import com.hbm.port.machine.slopperradiolysis.RtgPellets;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the keyforge/microwave/RTG slice: registration and original block
 * properties, the keyforge pin copy/randomise rules, the microwave power gate and 50 HE/t cooking
 * rate, the RTG {@code heat * 5} output with pellet decay, the original NBT keys, and the
 * microwave/key crafting recipes.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class KeyForgeMiscGameTests {

    @GameTest(template = "empty")
    public static void registrationsAndOriginalBlockProperties(GameTestHelper helper) {
        checkBlock(helper, "machine_keyforge", KeyForgeMiscRegistration.MACHINE_KEYFORGE.get(), "tile.machine_keyforge.name");
        checkBlock(helper, "machine_microwave", KeyForgeMiscRegistration.MACHINE_MICROWAVE.get(), "tile.machine_microwave.name");
        checkBlock(helper, "machine_rtg", KeyForgeMiscRegistration.MACHINE_RTG.get(), "tile.machine_rtg_grey.name");

        if (BuiltInRegistries.ITEM.get(id("machine_keyforge")) != KeyForgeMiscRegistration.MACHINE_KEYFORGE_ITEM.get()
                || BuiltInRegistries.ITEM.get(id("machine_microwave")) != KeyForgeMiscRegistration.MACHINE_MICROWAVE_ITEM.get()
                || BuiltInRegistries.ITEM.get(id("machine_rtg")) != KeyForgeMiscRegistration.MACHINE_RTG_ITEM.get()) {
            helper.fail("A keyforgemisc block item is not registered under its original id"); return;
        }
        if (BuiltInRegistries.ITEM.get(id("key")) != KeyForgeMiscRegistration.KEY.get()
                || BuiltInRegistries.ITEM.get(id("key_fake")) != KeyForgeMiscRegistration.KEY_FAKE.get()) {
            helper.fail("The key or key_fake item is not registered under its original id"); return;
        }
        if (BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(KeyForgeMiscRegistration.MACHINE_KEYFORGE_ENTITY.get()) == null
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(KeyForgeMiscRegistration.MACHINE_MICROWAVE_ENTITY.get()) == null
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(KeyForgeMiscRegistration.MACHINE_RTG_ENTITY.get()) == null) {
            helper.fail("A keyforgemisc block entity type is not registered"); return;
        }
        if (BuiltInRegistries.MENU.get(id("machine_keyforge")) != KeyForgeMiscRegistration.MACHINE_KEYFORGE_MENU.get()
                || BuiltInRegistries.MENU.get(id("machine_microwave")) != KeyForgeMiscRegistration.MACHINE_MICROWAVE_MENU.get()
                || BuiltInRegistries.MENU.get(id("machine_rtg")) != KeyForgeMiscRegistration.MACHINE_RTG_MENU.get()) {
            helper.fail("A keyforgemisc menu is not registered under its block id"); return;
        }
        helper.succeed();
    }

    private static void checkBlock(GameTestHelper helper, String id, Block block, String descriptionId) {
        if (BuiltInRegistries.BLOCK.get(id(id)) != block) {
            helper.fail(id + " is not registered under its original id"); return;
        }
        if (block.defaultDestroyTime() != 5.0F || block.getExplosionResistance() != 10.0F) {
            helper.fail(id + " lost the original hardness 5 / resistance 10"); return;
        }
        if (!block.getDescriptionId().equals(descriptionId)) {
            helper.fail(id + " lost its original " + descriptionId + " key"); return;
        }
        if (!block.getLootTable().equals(new ResourceLocation("hbm", "blocks/" + id))) {
            helper.fail(id + " does not use its own loot table"); return;
        }
        TagKey<Block> mineable = TagKey.create(Registries.BLOCK, new ResourceLocation("hbm", "keyforgemisc_mineable"));
        if (!block.builtInRegistryHolder().is(mineable)) {
            helper.fail(id + " is missing from hbm:keyforgemisc_mineable"); return;
        }
    }

    @GameTest(template = "empty")
    public static void keyforgeCopiesPinsAndRandomisesTheThirdSlot(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, KeyForgeMiscRegistration.MACHINE_KEYFORGE.get());
        KeyForgeEntity keyforge = (KeyForgeEntity) helper.getBlockEntity(pos);
        if (keyforge == null) { helper.fail("Keyforge block entity was not created"); return; }
        if (keyforge.getContainerSize() != 3) { helper.fail("Keyforge lost its three slots"); return; }
        if (keyforge.getSlotsForFace(Direction.DOWN)[0] != 1
                || keyforge.getSlotsForFace(Direction.UP)[0] != 0
                || keyforge.getSlotsForFace(Direction.NORTH)[0] != 2
                || keyforge.getSlotsForFace(Direction.EAST)[0] != 2) {
            helper.fail("Keyforge lost the original bottom 1 / top 0 / side 2 slot map"); return;
        }
        if (!((ItemKeyPin) KeyForgeMiscRegistration.KEY.get()).canTransfer()
                || ((ItemKeyPin) KeyForgeMiscRegistration.KEY_FAKE.get()).canTransfer()) {
            helper.fail("The key/key_fake transfer flags changed"); return;
        }

        ItemStack source = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(source, 4321);
        keyforge.setItem(0, source);
        keyforge.setItem(1, new ItemStack(KeyForgeMiscRegistration.KEY.get()));
        keyforge.setItem(2, new ItemStack(KeyForgeMiscRegistration.KEY.get()));
        keyforge.tick();

        if (ItemKeyPin.getPins(keyforge.getItem(1)) != 4321) {
            helper.fail("The keyforge did not copy the 4321 pin code into slot 1"); return;
        }
        int random = ItemKeyPin.getPins(keyforge.getItem(2));
        if (random < 100 || random > 999) {
            helper.fail("The keyforge randomised slot 2 to " + random + " instead of [100, 999]"); return;
        }

        ItemStack fake = new ItemStack(KeyForgeMiscRegistration.KEY_FAKE.get());
        ItemKeyPin.setPins(fake, 777);
        keyforge.setItem(0, fake);
        keyforge.setItem(1, new ItemStack(KeyForgeMiscRegistration.KEY.get()));
        keyforge.setItem(2, new ItemStack(KeyForgeMiscRegistration.KEY_FAKE.get()));
        keyforge.tick();

        if (ItemKeyPin.getPins(keyforge.getItem(1)) != 0 || ItemKeyPin.getPins(keyforge.getItem(2)) != 0) {
            helper.fail("The fake key was allowed to transfer or receive pins"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keyforgeNbtKeepsItemsAndName(GameTestHelper helper) {
        BlockState state = KeyForgeMiscRegistration.MACHINE_KEYFORGE.get().defaultBlockState();
        KeyForgeEntity keyforge = new KeyForgeEntity(BlockPos.ZERO, state);
        ItemStack key = new ItemStack(KeyForgeMiscRegistration.KEY.get());
        ItemKeyPin.setPins(key, 2468);
        keyforge.setItem(0, key);
        keyforge.setCustomName("Vault");

        CompoundTag saved = keyforge.saveWithFullMetadata();
        if (saved.getList("items", Tag.TAG_COMPOUND).size() != 1
                || saved.getList("items", Tag.TAG_COMPOUND).getCompound(0).getByte("slot") != 0
                || !saved.getString("name").equals("Vault")) {
            helper.fail("Keyforge NBT does not use the original items/slot/name keys"); return;
        }

        KeyForgeEntity loaded = new KeyForgeEntity(BlockPos.ZERO, state);
        loaded.load(saved);
        if (ItemKeyPin.getPins(loaded.getItem(0)) != 2468 || !"Vault".equals(loaded.getCustomName())) {
            helper.fail("Keyforge NBT did not survive a save/load round-trip"); return;
        }
        if (!loaded.getDisplayName().getString().equals("Vault")) {
            helper.fail("Keyforge custom name is not used as the menu title"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void microwaveDoesNothingWithoutPowerOrFood(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, KeyForgeMiscRegistration.MACHINE_MICROWAVE.get());
        MicrowaveEntity microwave = (MicrowaveEntity) helper.getBlockEntity(pos);
        if (microwave == null) { helper.fail("Microwave block entity was not created"); return; }
        if (microwave.getContainerSize() != 3 || microwave.getMaxPower() != 50_000L
                || MicrowaveEntity.CONSUMPTION != 50 || MicrowaveEntity.MAX_TIME != 300 || MicrowaveEntity.MAX_SPEED != 5) {
            helper.fail("Microwave lost its original slots or 50 HE/t / 300 progress / speed 5 constants"); return;
        }

        microwave.handleButtonPacket(0, 0);
        if (microwave.speed != 1) { helper.fail("The speed button did not set speed 1"); return; }
        microwave.handleButtonPacket(1, 0);
        if (microwave.speed != 0) { helper.fail("The speed button did not return to speed 0"); return; }

        microwave.handleButtonPacket(0, 0);
        microwave.setItem(MicrowaveEntity.SLOT_INPUT, new ItemStack(Items.POTATO));
        microwave.tick();
        if (microwave.time != 0 || microwave.getPower() != 0L || !microwave.getItem(MicrowaveEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The microwave ran with no power"); return;
        }

        microwave.setPower(49L);
        microwave.tick();
        if (microwave.time != 0) { helper.fail("The microwave consumed progress with only 49 HE"); return; }

        microwave.setPower(50L);
        microwave.tick();
        if (microwave.time != 2 || microwave.getPower() != 0L) {
            helper.fail("The 50 HE tick did not add speed*2 progress and empty the buffer"); return;
        }

        microwave.setPower(10_000L);
        microwave.setItem(MicrowaveEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        microwave.tick();
        if (microwave.time != 2 || !microwave.getItem(MicrowaveEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The microwave cooked a non-food smelting recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void microwaveCooksAtOriginalRate(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, KeyForgeMiscRegistration.MACHINE_MICROWAVE.get());
        MicrowaveEntity microwave = (MicrowaveEntity) helper.getBlockEntity(pos);
        if (microwave == null) { helper.fail("Microwave block entity was not created"); return; }

        microwave.setPower(50_000L);
        for (int i = 0; i < 4; i++) microwave.handleButtonPacket(0, 0);
        if (microwave.speed != 4) { helper.fail("Four speed clicks did not reach speed 4"); return; }
        microwave.setItem(MicrowaveEntity.SLOT_INPUT, new ItemStack(Items.POTATO));

        for (int i = 0; i < 38; i++) microwave.tick();
        if (microwave.time != 304) {
            helper.fail("38 ticks at speed 4 produced " + microwave.time + " progress instead of 304"); return;
        }
        if (!microwave.getItem(MicrowaveEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The microwave processed before the 300 progress threshold"); return;
        }

        microwave.tick();
        ItemStack output = microwave.getItem(MicrowaveEntity.SLOT_OUTPUT);
        if (microwave.time != 0 || !output.is(Items.BAKED_POTATO) || output.getCount() != 1
                || !microwave.getItem(MicrowaveEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The microwave did not turn the potato into one baked potato at 300 progress"); return;
        }
        if (microwave.getPower() != 48_100L) {
            helper.fail("The microwave consumed " + (50_000L - microwave.getPower()) + " HE instead of 38 * 50"); return;
        }

        for (int i = 0; i < 4; i++) microwave.handleButtonPacket(0, 0);
        if (microwave.speed != MicrowaveEntity.MAX_SPEED) {
            helper.fail("The speed button did not clamp at 5"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void microwaveNbtKeepsOnlyPowerAndSpeed(GameTestHelper helper) {
        BlockState state = KeyForgeMiscRegistration.MACHINE_MICROWAVE.get().defaultBlockState();
        MicrowaveEntity microwave = new MicrowaveEntity(BlockPos.ZERO, state);
        microwave.setPower(12_345L);
        microwave.handleButtonPacket(0, 0);
        microwave.handleButtonPacket(0, 0);
        microwave.time = 77;
        microwave.setItem(MicrowaveEntity.SLOT_INPUT, new ItemStack(Items.POTATO));

        CompoundTag saved = microwave.saveWithFullMetadata();
        if (saved.getLong("power") != 12_345L || saved.getInt("speed") != 2 || saved.contains("time")) {
            helper.fail("Microwave NBT does not use the original power/speed keys and transient time"); return;
        }

        MicrowaveEntity loaded = new MicrowaveEntity(BlockPos.ZERO, state);
        loaded.load(saved);
        if (loaded.getPower() != 12_345L || loaded.speed != 2 || loaded.time != 0
                || !loaded.getItem(MicrowaveEntity.SLOT_INPUT).is(Items.POTATO)) {
            helper.fail("Microwave NBT did not survive a save/load round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rtgOutputsHeatTimesFiveAndDecaysPellets(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, KeyForgeMiscRegistration.MACHINE_RTG.get());
        RtgEntity rtg = (RtgEntity) helper.getBlockEntity(pos);
        if (rtg == null) { helper.fail("RTG block entity was not created"); return; }
        if (rtg.getContainerSize() != 15 || rtg.getMaxPower() != 100_000L || RtgEntity.HEAT_MAX != 600) {
            helper.fail("RTG lost its fifteen slots, 100,000 HE buffer or 600 heat cap"); return;
        }
        if (rtg.getSlotsForFace(Direction.UP).length != 15 || rtg.canPlaceItem(0, new ItemStack(Items.DIAMOND))
                || rtg.canTakeItemThroughFace(0, ItemStack.EMPTY, Direction.UP)) {
            helper.fail("RTG automation rules changed"); return;
        }

        ItemStack pellet = new ItemStack(SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.GOLD));
        pellet.getOrCreateTag().putLong(RtgPelletItem.TAG_DEPLETION, 2L);
        rtg.setItem(0, pellet);

        rtg.tick();
        if (rtg.heat != 200 || rtg.getPower() != 1_000L) {
            helper.fail("One gold pellet did not produce 200 heat / 1,000 HE in the first tick"); return;
        }
        if (((RtgPelletItem) rtg.getItem(0).getItem()).lifespan(rtg.getItem(0)) != 1L) {
            helper.fail("The gold pellet did not decay from 2 to 1 tick"); return;
        }

        rtg.tick();
        if (rtg.heat != 200 || rtg.getPower() != 2_000L) {
            helper.fail("The second tick did not add another 1,000 HE"); return;
        }
        if (((RtgPelletItem) rtg.getItem(0).getItem()).lifespan(rtg.getItem(0)) != 0L) {
            helper.fail("The gold pellet did not decay from 1 to 0 ticks"); return;
        }

        rtg.tick();
        if (rtg.heat != 200 || rtg.getPower() != 3_000L
                || !rtg.getItem(0).is(SlopperRadiolysisRegistration.PELLET_RTG_DEPLETED.get())) {
            helper.fail("The depleted gold pellet was not replaced by the mercury depleted pellet"); return;
        }

        rtg.tick();
        if (rtg.heat != 0 || rtg.getPower() != 3_000L) {
            helper.fail("The depleted pellet still produced heat on the following tick"); return;
        }

        rtg.setPower(0L);
        rtg.setItem(0, new ItemStack(SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.LEAD)));
        rtg.setItem(1, new ItemStack(SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.LEAD)));
        rtg.tick();
        if (rtg.heat != RtgEntity.HEAT_MAX || rtg.getPower() != 3_000L) {
            helper.fail("Two 600-heat lead pellets did not clamp to 600 heat / 3,000 HE"); return;
        }
        if (!rtg.hasHeat() || !rtg.hasPower()) {
            helper.fail("The RTG reports no heat or power while both are present"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rtgNbtRoundTrip(GameTestHelper helper) {
        BlockState state = KeyForgeMiscRegistration.MACHINE_RTG.get().defaultBlockState();
        RtgEntity rtg = new RtgEntity(BlockPos.ZERO, state);
        rtg.heat = 123;
        rtg.setPower(4_567L);
        rtg.setItem(14, new ItemStack(SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.POLONIUM)));

        CompoundTag saved = rtg.saveWithFullMetadata();
        if (saved.getLong("power") != 4_567L || saved.getInt("heat") != 123
                || saved.getList("items", Tag.TAG_COMPOUND).size() != 1
                || saved.getList("items", Tag.TAG_COMPOUND).getCompound(0).getByte("slot") != 14) {
            helper.fail("RTG NBT does not use the original power/heat/items/slot keys"); return;
        }

        RtgEntity loaded = new RtgEntity(BlockPos.ZERO, state);
        loaded.load(saved);
        if (loaded.getPower() != 4_567L || loaded.heat != 123
                || !loaded.getItem(14).is(SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.POLONIUM))) {
            helper.fail("RTG NBT did not survive a save/load round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void microwaveAndKeyRecipesAreOriginal(GameTestHelper helper) {
        Recipe<?> microwaveRecipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "machine_microwave")).orElse(null);
        if (!(microwaveRecipe instanceof CraftingRecipe)) {
            helper.fail("The original microwave crafting recipe is missing"); return;
        }
        checkResult(helper, microwaveRecipe, KeyForgeMiscRegistration.MACHINE_MICROWAVE_ITEM.get(), 1);

        Map<Character, ItemStack> keys = Map.of(
                'I', new ItemStack(com.hbm.port.material.Components.PLATE_POLYMER.get()),
                'S', new ItemStack(HbmPort.PLATE_STEEL.get()),
                'G', new ItemStack(Items.GLASS_PANE),
                'M', new ItemStack(com.hbm.port.material.missing2.MissingItems2Registration.item("magnetron")),
                'D', new ItemStack(com.hbm.port.material.parts.PartsRegistration.item("motor")));
        checkPattern(helper, "hbm:machine_microwave",
                new String[]{ "III", "SGM", "IDI" }, keys,
                KeyForgeMiscRegistration.MACHINE_MICROWAVE_ITEM.get(), 1);

        Recipe<?> keyRecipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "key")).orElse(null);
        if (!(keyRecipe instanceof CraftingRecipe)) {
            helper.fail("The original key crafting recipe is missing"); return;
        }
        checkResult(helper, keyRecipe, KeyForgeMiscRegistration.KEY.get(), 1);
        checkPattern(helper, "hbm:key",
                new String[]{ "  B", " B ", "P  " },
                Map.of('B', new ItemStack(com.hbm.port.material.parts2.Parts2Registration.item("bolt_steel")),
                        'P', new ItemStack(HbmPort.PLATE_STEEL.get())),
                KeyForgeMiscRegistration.KEY.get(), 1);
        helper.succeed();
    }

    private static void checkResult(GameTestHelper helper, Recipe<?> recipe, Item item, int count) {
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!result.is(item) || result.getCount() != count) {
            helper.fail("Recipe " + recipe.getId() + " returned " + result + " instead of " + count + "x " + item);
        }
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            if (ingredient.getItems().length == 0) helper.fail("Unresolved ingredient in " + recipe.getId());
        }
    }

    private static void checkPattern(GameTestHelper helper, String recipeId, String[] pattern, Map<Character, ItemStack> keys,
                                     Item item, int count) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int column = 0; column < pattern[row].length(); column++) {
                char key = pattern[row].charAt(column);
                if (key != ' ') grid.setItem(row * 3 + column, keys.get(key).copy());
            }
        }
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(recipeId)).orElse(null);
        if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + recipeId + " does not match its original pattern"); return;
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(item) || result.getCount() != count) {
            helper.fail("Recipe " + recipeId + " assembled " + result + " instead of " + count + "x " + item); return;
        }
        var selected = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
        if (selected.isEmpty() || !selected.get().getResultItem(helper.getLevel().registryAccess()).is(item)) {
            helper.fail("The recipe manager does not select " + recipeId + " from the original grid");
        }
    }

    private static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
}
