package com.hbm.port.machine.shredder;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.machine.ShortSync;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the shredder: menu layout, recipe data, the exact 60 tick / five HE cycle,
 * the blade gate and wear, output blocking/distribution, NBT, sided rules, PowerNet delivery and
 * the recipe serializer round trip.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ShredderGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    private static final class FakeProvider implements IEnergyProvider {
        long power;
        final long max;
        FakeProvider(long power, long max) { this.power = power; this.max = max; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return true; }
    }

    @GameTest(template = "empty")
    public static void menuHasOriginalSlotsAndData(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }

        Player player = helper.makeMockPlayer();
        ShredderMenu menu = new ShredderMenu(0, player.getInventory(), shredder, shredder.data());
        if (menu.slots.size() != 66) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 66"); return; }

        for (int i = 0; i < 9; i++) {
            if (menu.getSlot(i).x != 44 + (i % 3) * 18 || menu.getSlot(i).y != 18 + (i / 3) * 18) {
                helper.fail("Input slot " + i + " is at the wrong position"); return;
            }
        }
        for (int i = 0; i < 18; i++) {
            if (menu.getSlot(9 + i).x != 116 + (i % 3) * 18 || menu.getSlot(9 + i).y != 18 + (i / 3) * 18) {
                helper.fail("Output slot " + i + " is at the wrong position"); return;
            }
        }
        int[][] tail = {{44, 108}, {80, 108}, {8, 108}};
        for (int i = 0; i < tail.length; i++) {
            if (menu.getSlot(27 + i).x != tail[i][0] || menu.getSlot(27 + i).y != tail[i][1]) {
                helper.fail("Blade/battery slot " + i + " is at the wrong position"); return;
            }
        }
        if (menu.getSlot(30).x != 8 || menu.getSlot(30).y != 151 || menu.getSlot(48).y != 187 || menu.getSlot(57).y != 209) {
            helper.fail("Player inventory slots are misplaced"); return;
        }

        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.STONE))) { helper.fail("Input slot rejected a shredder input"); return; }
        if (menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) {
            ShredderRecipe dirtRecipe = ShredderRecipes.find(helper.getLevel(), new ItemStack(Items.DIRT));
            helper.fail("Input slot accepted dirt; recipe=" + (dirtRecipe == null ? "null" : dirtRecipe.getId())
                    + " entityLevel=" + (shredder.getLevel() != null) + " slotContainer=" + menu.getSlot(0).container.getClass().getSimpleName());
            return;
        }
        if (menu.getSlot(0).mayPlace(steelBlades(0))) { helper.fail("Input slot accepted blades"); return; }
        if (menu.getSlot(9).mayPlace(new ItemStack(Items.GRAVEL))) { helper.fail("Output slot accepted an item"); return; }
        if (!menu.getSlot(27).mayPlace(steelBlades(0)) || !menu.getSlot(28).mayPlace(steelBlades(0))) { helper.fail("Blade slots rejected blades"); return; }
        if (menu.getSlot(27).mayPlace(new ItemStack(Items.STONE))) { helper.fail("Blade slot accepted a non-blade item"); return; }
        if (menu.getSlot(29).mayPlace(new ItemStack(Items.STONE))) { helper.fail("Inert battery slot accepted an item"); return; }

        shredder.setPower(9_876L);
        if (menu.power() != 9_876L) { helper.fail("Menu power is " + menu.power()); return; }
        if (menu.rawData(0) != ShortSync.low(9_876) || menu.rawData(1) != ShortSync.high(9_876)
                || ShortSync.join(menu.rawData(0), menu.rawData(1)) != 9_876L) {
            helper.fail("Menu power words are wrong"); return;
        }
        if (menu.maxProgress() != 60) { helper.fail("Menu max progress is not 60"); return; }

        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(200));
        if (menu.gearLeft() != 1 || menu.gearRight() != 2) { helper.fail("Menu blade gear states are wrong"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesMatchPortedOriginals(GameTestHelper helper) {
        requireOutput(helper, new ItemStack(Items.STONE), new Item[] {Items.GRAVEL}, 1);
        requireOutput(helper, new ItemStack(Items.COPPER_ORE), new Item[] {HbmPort.POWDER_COPPER.get()}, 2);
        requireOutput(helper, new ItemStack(HbmPort.ORE_COPPER.get()), new Item[] {HbmPort.POWDER_COPPER.get()}, 2);
        requireOutput(helper, new ItemStack(HbmPort.INGOT_STEEL.get()), new Item[] {HbmPort.POWDER_STEEL.get()}, 1);
        requireOutput(helper, new ItemStack(HbmPort.BLOCK_STEEL.get().asItem()), new Item[] {HbmPort.POWDER_STEEL.get()}, 9);
        requireOutput(helper, new ItemStack(HbmPort.ORE_SULFUR.get()), new Item[] {HbmPort.SULFUR.get()}, 2);
        requireOutput(helper, new ItemStack(HbmPort.ORE_ALUMINIUM.get()), new Item[] {HbmPort.CHUNK_CRYOLITE.get()}, 2);
        requireOutput(helper, new ItemStack(Items.SUGAR_CANE), new Item[] {Items.SUGAR}, 3);

        if (ShredderRecipes.getOutputs(helper.getLevel(), new ItemStack(Items.DIRT)) != null) {
            helper.fail("Dirt matched a shredder recipe"); return;
        }
        if (ShredderRecipes.getShredderResult(helper.getLevel(), new ItemStack(Items.STONE)) == null) {
            helper.fail("Single-result lookup failed for stone"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "shredder_stone")).orElse(null) == null) {
            helper.fail("Missing hbm:shredder_stone recipe"); return;
        }
        net.minecraft.world.item.crafting.Recipe<?> steelRecipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "blades_steel")).orElse(null);
        net.minecraft.world.item.crafting.Recipe<?> titaniumRecipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "blades_titanium")).orElse(null);
        if (!(steelRecipe instanceof net.minecraft.world.item.crafting.CraftingRecipe steel)
                || !(titaniumRecipe instanceof net.minecraft.world.item.crafting.CraftingRecipe titanium)
                || !steel.getResultItem(helper.getLevel().registryAccess()).is(ShredderRegistration.BLADES_STEEL.get())
                || !titanium.getResultItem(helper.getLevel().registryAccess()).is(ShredderRegistration.BLADES_TITANIUM.get())) {
            helper.fail("Blade crafting recipes are missing or have the wrong result"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void processesInSixtyTicksAtFivePower(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        shredder.setPower(1_000L);
        shredder.setItem(0, new ItemStack(Items.STONE));
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(0));

        for (int i = 0; i < 59; i++) tick(helper, shredder);
        if (shredder.progress() != 59) { helper.fail("Progress after 59 ticks is " + shredder.progress()); return; }
        if (shredder.getPower() != 705L) { helper.fail("Power after 59 ticks is " + shredder.getPower() + " instead of 705"); return; }
        if (!shredder.getItem(ShredderEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("Output appeared before 60 ticks"); return; }
        if (shredder.soundCycle() != 9) { helper.fail("Sound cycle after 59 ticks is " + shredder.soundCycle()); return; }

        tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getPower() != 700L) { helper.fail("60th tick did not finish at 300 HE total"); return; }
        if (!shredder.getItem(ShredderEntity.SLOT_OUTPUT).is(Items.GRAVEL) || shredder.getItem(ShredderEntity.SLOT_OUTPUT).getCount() != 1) {
            helper.fail("60 ticks did not produce one gravel"); return;
        }
        if (!shredder.getItem(0).isEmpty()) { helper.fail("Input was not consumed"); return; }
        if (shredder.getItem(ShredderEntity.SLOT_BLADE_LEFT).getDamageValue() != 1
                || shredder.getItem(ShredderEntity.SLOT_BLADE_RIGHT).getDamageValue() != 1) {
            helper.fail("Both blades did not wear by one"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void bladesAreRequiredAndWearToBroken(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        shredder.setPower(10_000L);
        shredder.setItem(0, new ItemStack(Items.STONE));

        for (int i = 0; i < 5; i++) tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getPower() != 10_000L) { helper.fail("Shredder ran without blades"); return; }

        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        for (int i = 0; i < 5; i++) tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getPower() != 10_000L) { helper.fail("Shredder ran with one blade"); return; }

        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(0));
        tick(helper, shredder);
        if (shredder.progress() != 1) { helper.fail("Shredder did not start with two fresh blades"); return; }

        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(199));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(199));
        if (shredder.getGearLeft() != 1 || shredder.getGearRight() != 1) { helper.fail("Fresh blade gear state is wrong"); return; }
        for (int i = 0; i < 59; i++) tick(helper, shredder);
        if (shredder.getGearLeft() != 2 || shredder.getGearRight() != 2) { helper.fail("Blades did not move to gear state 2 at half durability"); return; }
        if (shredder.getItem(ShredderEntity.SLOT_BLADE_LEFT).getDamageValue() != 200) { helper.fail("Steel blade damage after one item is not 200"); return; }

        shredder.setItem(0, new ItemStack(Items.STONE));
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(399));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(399));
        shredder.setPower(10_000L);
        for (int i = 0; i < 60; i++) tick(helper, shredder);
        if (shredder.getGearLeft() != 3 || shredder.getGearRight() != 3) { helper.fail("Broken blades did not reach gear state 3"); return; }
        int damage = shredder.getItem(ShredderEntity.SLOT_BLADE_LEFT).getDamageValue();
        tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getItem(ShredderEntity.SLOT_BLADE_LEFT).getDamageValue() != damage) {
            helper.fail("Shredder ran with broken blades"); return;
        }

        ShredderEntity titanium = setup(helper, new BlockPos(3, 1, 1));
        if (titanium == null) { helper.fail("Missing titanium test shredder"); return; }
        titanium.setPower(1_000L);
        titanium.setItem(0, new ItemStack(Items.STONE));
        titanium.setItem(ShredderEntity.SLOT_BLADE_LEFT, titaniumBlades(0));
        titanium.setItem(ShredderEntity.SLOT_BLADE_RIGHT, titaniumBlades(0));
        for (int i = 0; i < 60; i++) tick(helper, new BlockPos(3, 1, 1), titanium);
        if (titanium.getItem(ShredderEntity.SLOT_BLADE_LEFT).getMaxDamage() != 500
                || titanium.getItem(ShredderEntity.SLOT_BLADE_LEFT).getDamageValue() != 1) {
            helper.fail("Titanium blade durability is not 500 or did not wear"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerEdgeAndIdleReset(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        shredder.setItem(0, new ItemStack(Items.STONE));
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(0));

        shredder.setPower(1L);
        tick(helper, shredder);
        if (shredder.progress() != 1 || shredder.getPower() != -4L) { helper.fail("One HE did not start the cycle and overshoot to -4"); return; }
        tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getPower() != -4L) { helper.fail("The original power > 0 gate did not stop the cycle"); return; }

        shredder.setPower(5L);
        tick(helper, shredder);
        if (shredder.progress() != 1 || shredder.getPower() != 0L) { helper.fail("Five HE did not start exactly one tick"); return; }
        tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getPower() != 0L) { helper.fail("Idle shredder kept progress with zero power"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outputBlockingAndDistribution(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        shredder.setPower(10_000L);
        shredder.setItem(0, new ItemStack(Items.STONE));
        shredder.setItem(1, new ItemStack(Items.STONE));
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(0));

        for (int i = 0; i < 18; i++) shredder.setItem(ShredderEntity.SLOT_OUTPUT + i, new ItemStack(Items.DIRT, 64));
        for (int i = 0; i < 5; i++) tick(helper, shredder);
        if (shredder.progress() != 0 || shredder.getPower() != 10_000L) { helper.fail("Shredder processed with all 18 outputs blocked"); return; }

        shredder.setItem(ShredderEntity.SLOT_OUTPUT + 17, ItemStack.EMPTY);
        for (int i = 0; i < 60; i++) tick(helper, shredder);
        ItemStack last = shredder.getItem(ShredderEntity.SLOT_OUTPUT + 17);
        if (!last.is(Items.GRAVEL) || last.getCount() != 2) { helper.fail("Both input items were not distributed into the only free slot"); return; }
        if (!shredder.getItem(0).isEmpty()) { helper.fail("Input stack was not fully consumed"); return; }

        shredder.setItem(0, new ItemStack(Items.STONE));
        shredder.setItem(ShredderEntity.SLOT_OUTPUT + 17, ItemStack.EMPTY);
        shredder.setItem(ShredderEntity.SLOT_OUTPUT, new ItemStack(Items.GRAVEL, 63));
        shredder.setPower(10_000L);
        for (int i = 0; i < 60; i++) tick(helper, shredder);
        if (shredder.getItem(ShredderEntity.SLOT_OUTPUT).getCount() != 64) { helper.fail("Output did not merge up to the stack limit"); return; }

        for (int i = 0; i < 18; i++) shredder.setItem(ShredderEntity.SLOT_OUTPUT + i, new ItemStack(Items.GRAVEL, 64));
        if (shredder.canProcess()) { helper.fail("canProcess accepted eighteen full matching outputs"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadKeepsPowerProgressAndBlades(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        shredder.setPower(10_000L);
        shredder.setItem(0, new ItemStack(Items.STONE, 3));
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(0));
        for (int i = 0; i < 42; i++) tick(helper, shredder);
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(123));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(321));
        shredder.setItem(ShredderEntity.SLOT_BATTERY, new ItemStack(Items.DIRT, 2));
        shredder.setCustomName("Test Shredder");

        CompoundTag tag = shredder.saveWithFullMetadata();
        if (tag.getLong("powerTime") != 9_790L || tag.getInt("progress") != 42 || !tag.getString("name").equals("Test Shredder")) {
            helper.fail("NBT did not use powerTime/progress/name"); return;
        }
        ShredderEntity loaded = new ShredderEntity(helper.absolutePos(ANCHOR), helper.getLevel().getBlockState(helper.absolutePos(ANCHOR)));
        loaded.load(tag);
        if (loaded.getPower() != 9_790L || loaded.progress() != 42 || !loaded.hasCustomName()
                || !loaded.getDisplayName().getString().equals("Test Shredder")) {
            helper.fail("Power, progress or custom name did not survive save and reload"); return;
        }
        if (loaded.getItem(0).getCount() != 3 || loaded.getItem(ShredderEntity.SLOT_BLADE_LEFT).getDamageValue() != 123
                || loaded.getItem(ShredderEntity.SLOT_BLADE_RIGHT).getDamageValue() != 321
                || !loaded.getItem(ShredderEntity.SLOT_BATTERY).is(Items.DIRT) || loaded.getItem(ShredderEntity.SLOT_BATTERY).getCount() != 2) {
            helper.fail("Inventory did not survive save and reload"); return;
        }
        if (loaded.soundCycle() != 0) { helper.fail("Runtime sound cycle must not be saved"); return; }
        loaded.setRemoved();
        if (loaded.isLoaded()) { helper.fail("Removed shredder still reports itself loaded"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidedInventoryRules(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        if (shredder.getSlotsForFace(Direction.UP).length != 30) { helper.fail("Sided slot list is not the original thirty slots"); return; }

        shredder.setItem(0, new ItemStack(Items.STONE, 64));
        if (shredder.canPlaceItemThroughFace(0, new ItemStack(Items.STONE), Direction.UP)) {
            helper.fail("Even-fill rule accepted an insertion while the first nine slots are not all full"); return;
        }
        for (int i = 0; i < 9; i++) shredder.setItem(i, new ItemStack(Items.STONE, 64));
        if (!shredder.canPlaceItemThroughFace(0, new ItemStack(Items.STONE), Direction.UP)) {
            helper.fail("Even-fill rule rejected an insertion when all first nine slots are full"); return;
        }
        if (shredder.canPlaceItemThroughFace(1, new ItemStack(Items.DIRT), Direction.UP)) {
            helper.fail("Input face accepted an item without a recipe"); return;
        }
        if (shredder.canPlaceItemThroughFace(9, new ItemStack(Items.GRAVEL), Direction.UP)) {
            helper.fail("Output slot accepted an item through a face"); return;
        }
        if (!shredder.canPlaceItemThroughFace(27, steelBlades(0), Direction.UP)) {
            helper.fail("Blade slot rejected blades through a face"); return;
        }
        if (shredder.canPlaceItemThroughFace(29, new ItemStack(Items.STONE), Direction.UP)) {
            helper.fail("Inert battery slot accepted an item through a face"); return;
        }

        if (!shredder.canTakeItemThroughFace(9, new ItemStack(Items.GRAVEL), Direction.DOWN)) {
            helper.fail("Output slot is not extractable"); return;
        }
        if (shredder.canTakeItemThroughFace(0, new ItemStack(Items.STONE), Direction.DOWN)) {
            helper.fail("Input slot is extractable"); return;
        }
        if (shredder.canTakeItemThroughFace(27, steelBlades(399), Direction.DOWN)) {
            helper.fail("Worn blade is extractable before it breaks"); return;
        }
        if (!shredder.canTakeItemThroughFace(27, steelBlades(400), Direction.DOWN)) {
            helper.fail("Broken blade is not extractable"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerNetChargesTheShredder(GameTestHelper helper) {
        ShredderEntity shredder = setup(helper);
        if (shredder == null) { helper.fail("Missing shredder block entity"); return; }
        shredder.setItem(0, new ItemStack(Items.STONE));
        shredder.setItem(ShredderEntity.SLOT_BLADE_LEFT, steelBlades(0));
        shredder.setItem(ShredderEntity.SLOT_BLADE_RIGHT, steelBlades(0));
        if (shredder.getMaxPower() != 10_000L || shredder.getReceiverSpeed() != 10_000L) { helper.fail("Receiver capacity or speed is not 10,000"); return; }

        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(10_000L, 100_000L);
        net.addProvider(provider);
        net.addReceiver(shredder);
        net.update();
        if (shredder.getPower() != 10_000L || provider.power != 0L || net.energyTracker != 10_000L) {
            helper.fail("PowerNet did not charge the shredder from the fake provider"); return;
        }

        for (int i = 0; i < 60; i++) tick(helper, shredder);
        if (shredder.getPower() != 9_700L || !shredder.getItem(ShredderEntity.SLOT_OUTPUT).is(Items.GRAVEL)) {
            helper.fail("Powered shredder did not run the first recipe"); return;
        }

        provider.power = 1_000L;
        shredder.setPower(0L);
        if (shredder.transferPower(15_000L) != 5_000L) { helper.fail("transferPower did not report the overshoot at maxPower"); return; }
        shredder.setPower(10_000L);
        net.update();
        if (shredder.getPower() != 10_000L || provider.power != 1_000L) { helper.fail("Full shredder absorbed provider power"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void serializerRoundTrip(GameTestHelper helper) {
        ShredderRecipe coal = (ShredderRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "shredder_ore_copper"))
                .orElseThrow(() -> new IllegalStateException("Missing shredder_ore_copper"));
        ShredderRecipe.Serializer serializer = (ShredderRecipe.Serializer) ShredderRegistration.SHREDDER_SERIALIZER.get();
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        serializer.toNetwork(buffer, coal);
        ShredderRecipe copy = serializer.fromNetwork(coal.getId(), buffer);
        if (buffer.readableBytes() != 0) { helper.fail("Shredder serializer left bytes in the buffer"); return; }
        if (!copy.getIngredients().get(0).test(new ItemStack(Items.COPPER_ORE))) { helper.fail("Tag ingredient did not survive the network round trip"); return; }
        ItemStack[] outputs = copy.copyOutputs();
        if (outputs.length != 1 || !outputs[0].is(HbmPort.POWDER_COPPER.get()) || outputs[0].getCount() != 2) {
            helper.fail("Shredder output did not survive the network round trip"); return;
        }

        JsonObject json = new JsonObject();
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", "minecraft:stone");
        json.add("ingredient", ingredient);
        JsonArray outputsJson = new JsonArray();
        for (int i = 0; i < 18; i++) {
            JsonObject output = new JsonObject();
            output.addProperty("item", i % 2 == 0 ? "minecraft:gravel" : "minecraft:sand");
            output.addProperty("count", i + 1);
            outputsJson.add(output);
        }
        json.add("outputs", outputsJson);
        ShredderRecipe eighteen = serializer.fromJson(new ResourceLocation("hbm", "test_eighteen"), json);
        if (eighteen.outputCount() != 18 || eighteen.copyOutputs()[17].getCount() != 18) { helper.fail("Eighteen-output recipe did not parse"); return; }
        buffer.clear();
        serializer.toNetwork(buffer, eighteen);
        ShredderRecipe eighteenCopy = serializer.fromNetwork(eighteen.getId(), buffer);
        ItemStack[] copies = eighteenCopy.copyOutputs();
        if (buffer.readableBytes() != 0 || copies.length != 18 || !copies[0].is(Items.GRAVEL) || copies[0].getCount() != 1
                || !copies[17].is(Items.SAND) || copies[17].getCount() != 18) {
            helper.fail("Eighteen-output recipe did not round-trip"); return;
        }

        outputsJson.add(outputsJson.get(0));
        boolean rejected = false;
        try {
            serializer.fromJson(new ResourceLocation("hbm", "test_nineteen"), json);
        } catch (JsonSyntaxException expected) {
            rejected = true;
        }
        if (!rejected) { helper.fail("Serializer accepted nineteen outputs"); return; }
        helper.succeed();
    }

    private static ShredderEntity setup(GameTestHelper helper) {
        return setup(helper, ANCHOR);
    }

    private static ShredderEntity setup(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ShredderRegistration.SHREDDER.get());
        return helper.getBlockEntity(pos) instanceof ShredderEntity shredder ? shredder : null;
    }

    private static void tick(GameTestHelper helper, ShredderEntity shredder) {
        tick(helper, ANCHOR, shredder);
    }

    private static void tick(GameTestHelper helper, BlockPos pos, ShredderEntity shredder) {
        BlockPos absolute = helper.absolutePos(pos);
        ShredderEntity.serverTick(helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), shredder);
    }

    private static ItemStack steelBlades(int damage) { return blades(ShredderRegistration.BLADES_STEEL.get(), damage); }
    private static ItemStack titaniumBlades(int damage) { return blades(ShredderRegistration.BLADES_TITANIUM.get(), damage); }

    private static ItemStack blades(Item item, int damage) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(damage);
        return stack;
    }

    private static void requireOutput(GameTestHelper helper, ItemStack input, Item[] expectedItems, int expectedCount) {
        ItemStack[] outputs = ShredderRecipes.getOutputs(helper.getLevel(), input);
        if (outputs == null) { helper.fail("No shredder recipe for " + input); return; }
        if (outputs.length != expectedItems.length) { helper.fail("Unexpected output count for " + input); return; }
        for (int i = 0; i < outputs.length; i++) {
            if (!outputs[i].is(expectedItems[i]) || outputs[i].getCount() != expectedCount) {
                helper.fail("Unexpected output for " + input + ": " + outputs[i]); return;
            }
        }
    }
}
