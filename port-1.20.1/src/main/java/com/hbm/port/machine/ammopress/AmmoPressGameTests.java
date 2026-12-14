package com.hbm.port.machine.ammopress;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AmmoPressGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final BlockPos EXTRA = new BlockPos(4, 1, 1);

    @GameTest(template = "empty")
    public static void ammoPressRegistrationsAndProperties(GameTestHelper helper) {
        if (ForgeRegistries.BLOCKS.getKey(AmmoPressRegistration.AMMO_PRESS.get()) == null
                || !ForgeRegistries.BLOCKS.getKey(AmmoPressRegistration.AMMO_PRESS.get()).equals(new ResourceLocation("hbm", "machine_ammo_press"))
                || !ForgeRegistries.BLOCKS.getKey(AmmoPressRegistration.AUTOCRAFTER.get()).equals(new ResourceLocation("hbm", "machine_autocrafter"))
                || !ForgeRegistries.ITEMS.getKey(AmmoPressRegistration.AMMO_PRESS_ITEM.get()).equals(new ResourceLocation("hbm", "machine_ammo_press"))
                || !ForgeRegistries.ITEMS.getKey(AmmoPressRegistration.AUTOCRAFTER_ITEM.get()).equals(new ResourceLocation("hbm", "machine_autocrafter"))) {
            helper.fail("Ammo press or autocrafter is not registered under its original id");
            return;
        }
        if (AmmoPressRegistration.AMMO_PRESS_ENTITY.get() == null || AmmoPressRegistration.AMMO_PRESS_PART_ENTITY.get() == null
                || AmmoPressRegistration.AUTOCRAFTER_ENTITY.get() == null || AmmoPressRegistration.AMMO_PRESS_MENU.get() == null
                || AmmoPressRegistration.AUTOCRAFTER_MENU.get() == null) {
            helper.fail("Ammo press or autocrafter registration object is missing");
            return;
        }
        BlockState press = AmmoPressRegistration.AMMO_PRESS.get().defaultBlockState();
        BlockState crafter = AmmoPressRegistration.AUTOCRAFTER.get().defaultBlockState();
        if (press.getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 5.0F
                || crafter.getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 10.0F
                || AmmoPressRegistration.AMMO_PRESS.get().getExplosionResistance() != 10.0F
                || AmmoPressRegistration.AUTOCRAFTER.get().getExplosionResistance() != 20.0F) {
            helper.fail("Machine hardness or resistance does not match ModBlocks");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressRecipeTableIsExact(GameTestHelper helper) {
        if (AmmoPressRecipes.recipeCount() != 13) {
            helper.fail("Ammo press ported " + AmmoPressRecipes.recipeCount() + " recipes instead of 13");
            return;
        }
        Object[][] expected = {
                {"ammo_flame_napalm", 1}, {"ammo_capacitor", 4}, {"ammo_capacitor_overcharge", 4},
                {"ammo_capacitor_ir", 4}, {"ammo_tau_uranium", 16}, {"ammo_coil_tungsten", 4},
                {"ammo_coil_ferrouranium", 4}, {"ammo_nuke_standard", 1}, {"ammo_nuke_demo", 1},
                {"ammo_nuke_high", 1}, {"ammo_nuke_tots", 1}, {"ammo_nuke_balefire", 1},
                {"ammo_dgk", 1}
        };
        for (Object[] entry : expected) {
            int index = AmmoPressRecipes.indexOf((String) entry[0]);
            if (index < 0) {
                helper.fail("Missing ported ammo press recipe " + entry[0]);
                return;
            }
            ItemStack output = AmmoPressRecipes.output(AmmoPressRecipes.get(index));
            if (output.isEmpty() || !output.is(hbm((String) entry[0])) || output.getCount() != (int) entry[1]) {
                helper.fail("Wrong output for ammo press recipe " + entry[0]);
                return;
            }
        }
        if (AmmoPressRecipes.indexOf("ammo_m357_bp") >= 0 || AmmoPressRecipes.indexOf("ammo_g12") >= 0
                || AmmoPressRecipes.indexOf("ammo_rocket_he") >= 0) {
            helper.fail("A casing recipe that the port cannot support was ported anyway");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressCraftsExactRecipeInstantlyWithoutPower(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AMMO_PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof AmmoPressEntity press)) {
            helper.fail("Missing ammo press block entity");
            return;
        }
        if (IEnergyReceiver.class.isInstance(press)) {
            helper.fail("The original ammo press is not powered, but the port implements IEnergyReceiver");
            return;
        }
        int index = AmmoPressRecipes.indexOf("ammo_capacitor");
        press.selectedRecipe = index;
        press.setItem(1, new ItemStack(hbm("ingot_polymer"), 2));
        press.setItem(4, new ItemStack(hbm("billet_silicon"), 8));
        press.setItem(7, new ItemStack(hbm("ingot_bakelite"), 2));
        AmmoPressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (!press.getItem(9).is(hbm("ammo_capacitor")) || press.getItem(9).getCount() != 8) {
            helper.fail("Ammo press did not run the recipe twice in one tick");
            return;
        }
        if (!press.getItem(1).isEmpty() || !press.getItem(4).isEmpty() || !press.getItem(7).isEmpty()) {
            helper.fail("Ammo press did not consume the exact ingredient counts");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressStopsWhenOutputIsBlockedOrNothingSelected(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AMMO_PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof AmmoPressEntity press)) {
            helper.fail("Missing ammo press block entity");
            return;
        }
        int index = AmmoPressRecipes.indexOf("ammo_coil_tungsten");
        press.selectedRecipe = index;
        press.setItem(4, new ItemStack(hbm("ingot_tungsten")));
        press.setItem(9, new ItemStack(Items.DIRT));
        AmmoPressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (press.getItem(4).getCount() != 1 || !press.getItem(9).is(Items.DIRT)) {
            helper.fail("Ammo press consumed the input while the output slot was blocked");
            return;
        }
        press.setItem(9, ItemStack.EMPTY);
        press.selectedRecipe = -1;
        AmmoPressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (press.getItem(4).getCount() != 1) {
            helper.fail("Ammo press crafted with no recipe selected");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressMenuLayoutAndSelection(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AMMO_PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof AmmoPressEntity press)) {
            helper.fail("Missing ammo press block entity");
            return;
        }
        Player player = helper.makeMockPlayer();
        AmmoPressMenu menu = new AmmoPressMenu(0, player.getInventory(), press, press.data());
        if (menu.slots.size() != 46) {
            helper.fail("Ammo press menu has " + menu.slots.size() + " slots instead of 46");
            return;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (menu.slots.get(slot).x != 116 + (slot % 3) * 18 || menu.slots.get(slot).y != 18 + (slot / 3) * 18) {
                helper.fail("Ammo press input slot " + slot + " is at the wrong position");
                return;
            }
        }
        if (menu.slots.get(9).x != 134 || menu.slots.get(9).y != 72) {
            helper.fail("Ammo press output slot is at the wrong position");
            return;
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = 10 + row * 9 + column;
                if (menu.slots.get(index).x != 8 + column * 18 || menu.slots.get(index).y != 118 + row * 18) {
                    helper.fail("Ammo press player slot " + index + " is at the wrong position");
                    return;
                }
            }
        }
        int selection = AmmoPressRecipes.indexOf("ammo_dgk");
        menu.clickMenuButton(player, selection);
        if (press.selectedRecipe != selection || menu.selectedRecipe() != selection) {
            helper.fail("Ammo press menu did not select the recipe");
            return;
        }
        menu.clickMenuButton(player, selection);
        if (press.selectedRecipe != -1) {
            helper.fail("Clicking the selected recipe did not deselect it");
            return;
        }
        press.selectedRecipe = selection;
        if (!press.canPlaceItem(1, new ItemStack(hbm("ingot_steel")))
                || !press.canPlaceItem(4, new ItemStack(hbm("ballistite")))
                || press.canPlaceItem(0, new ItemStack(hbm("ingot_steel")))
                || press.canPlaceItem(9, new ItemStack(hbm("ammo_dgk")))
                || menu.slots.get(9).mayPlace(new ItemStack(hbm("ammo_dgk")))) {
            helper.fail("Ammo press automation slot rules do not follow the selected recipe");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressPlacementPartsAndDismantle(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AMMO_PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof AmmoPressEntity press)) {
            helper.fail("Missing ammo press block entity");
            return;
        }
        AmmoPressBlock.createParts(helper.getLevel(), core, false);
        for (int[] offset : AmmoPressPartBlock.OFFSETS_X) {
            BlockPos part = core.offset(offset[0], offset[1], 0);
            if (!helper.getLevel().getBlockState(part).is(AmmoPressRegistration.AMMO_PRESS_PART.get())) {
                helper.fail("Ammo press part is missing at " + offset[0] + "," + offset[1]);
                return;
            }
        }
        BlockPos part = core.offset(-1, 1, 0);
        BlockEntity partEntity = helper.getLevel().getBlockEntity(part);
        if (partEntity == null || !partEntity.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, net.minecraft.core.Direction.NORTH).isPresent()) {
            helper.fail("Ammo press part does not proxy the core inventory");
            return;
        }
        press.setItem(0, new ItemStack(Items.DIAMOND));
        helper.getLevel().destroyBlock(part, true);
        if (helper.getLevel().getBlockState(core).is(AmmoPressRegistration.AMMO_PRESS.get())) {
            helper.fail("Breaking an ammo press part left the core behind");
            return;
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4));
        long machines = drops.stream().filter(entity -> entity.getItem().is(AmmoPressRegistration.AMMO_PRESS_ITEM.get())).count();
        boolean diamond = drops.stream().anyMatch(entity -> entity.getItem().is(Items.DIAMOND));
        if (machines != 1 || !diamond) {
            helper.fail("Ammo press dismantle dropped " + machines + " machines, diamond=" + diamond);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void autocrafterCraftsOriginalMachineRecipe(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AUTOCRAFTER.get());
        if (!(helper.getBlockEntity(CORE) instanceof AutocrafterEntity crafter)) {
            helper.fail("Missing autocrafter block entity");
            return;
        }
        fillAmmoPressTemplate(crafter);
        crafter.updateTemplateGrid();
        if (crafter.recipeCount() < 1 || !crafter.getItem(9).is(AmmoPressRegistration.AMMO_PRESS_ITEM.get())) {
            helper.fail("Autocrafter did not find the original ammo press crafting recipe");
            return;
        }
        fillAmmoPressGrid(crafter);
        crafter.setPower(AutocrafterEntity.CONSUMPTION);
        AutocrafterEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), crafter);
        if (!crafter.getItem(19).is(AmmoPressRegistration.AMMO_PRESS_ITEM.get()) || crafter.getItem(19).getCount() != 1) {
            helper.fail("Autocrafter did not craft the original ammo press recipe");
            return;
        }
        if (crafter.getPower() != 0 || !crafter.getItem(10).isEmpty() || !crafter.getItem(18).isEmpty()) {
            helper.fail("Autocrafter did not consume 100 HE and the nine ingredients");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void autocrafterNeedsPowerAndOutputRoom(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AUTOCRAFTER.get());
        if (!(helper.getBlockEntity(CORE) instanceof AutocrafterEntity crafter)) {
            helper.fail("Missing autocrafter block entity");
            return;
        }
        fillAmmoPressTemplate(crafter);
        crafter.updateTemplateGrid();
        fillAmmoPressGrid(crafter);
        crafter.setPower(AutocrafterEntity.CONSUMPTION - 1);
        AutocrafterEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), crafter);
        if (!crafter.getItem(19).isEmpty() || crafter.getPower() != AutocrafterEntity.CONSUMPTION - 1 || crafter.getItem(10).isEmpty()) {
            helper.fail("Autocrafter crafted without enough power");
            return;
        }
        crafter.setPower(AutocrafterEntity.CONSUMPTION * 10);
        crafter.setItem(19, new ItemStack(AmmoPressRegistration.AMMO_PRESS_ITEM.get(), 64));
        AutocrafterEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), crafter);
        if (crafter.getItem(19).getCount() != 64 || crafter.getPower() != AutocrafterEntity.CONSUMPTION * 10 || crafter.getItem(10).isEmpty()) {
            helper.fail("Autocrafter crafted into a full output slot");
            return;
        }
        crafter.setItem(19, ItemStack.EMPTY);
        AutocrafterEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), crafter);
        if (!crafter.getItem(19).is(AmmoPressRegistration.AMMO_PRESS_ITEM.get()) || crafter.getPower() != AutocrafterEntity.CONSUMPTION * 9) {
            helper.fail("Autocrafter did not resume after the output was cleared");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autocrafterPowerAndTimingConstantsMatchOriginal(GameTestHelper helper) {
        if (AutocrafterEntity.CONSUMPTION != 100 || AutocrafterEntity.MAX_POWER != 10_000L
                || AmmoPressEntity.SLOT_COUNT != 10 || AutocrafterEntity.SLOT_COUNT != 21) {
            helper.fail("Machine slot count, power or capacity differs from the original");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autocrafterMenuLayoutAndPatternModes(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AUTOCRAFTER.get());
        if (!(helper.getBlockEntity(CORE) instanceof AutocrafterEntity crafter)) {
            helper.fail("Missing autocrafter block entity");
            return;
        }
        Player player = helper.makeMockPlayer();
        AutocrafterMenu menu = new AutocrafterMenu(0, player.getInventory(), crafter, crafter.data());
        if (menu.slots.size() != 57) {
            helper.fail("Autocrafter menu has " + menu.slots.size() + " slots instead of 57");
            return;
        }
        int[][] coordinates = {{44, 22}, {116, 40}, {44, 86}, {116, 104}, {17, 99}};
        int[] indices = {0, 9, 10, 19, 20};
        for (int i = 0; i < coordinates.length; i++) {
            if (menu.slots.get(indices[i]).x != coordinates[i][0] || menu.slots.get(indices[i]).y != coordinates[i][1]) {
                helper.fail("Autocrafter slot " + indices[i] + " is at the wrong position");
                return;
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = 21 + row * 9 + column;
                if (menu.slots.get(index).x != 8 + column * 18 || menu.slots.get(index).y != 158 + row * 18) {
                    helper.fail("Autocrafter player slot " + index + " is at the wrong position");
                    return;
                }
            }
        }
        for (int column = 0; column < 9; column++) {
            if (menu.slots.get(48 + column).y != 216) {
                helper.fail("Autocrafter hotbar slot is at the wrong position");
                return;
            }
        }
        crafter.setItem(0, new ItemStack(Items.IRON_INGOT));
        crafter.templateChanged(0);
        if (crafter.pattern().mode(0) == null) {
            helper.fail("Autocrafter did not initialise the template mode");
            return;
        }
        String first = crafter.pattern().mode(0);
        menu.clicked(0, 1, ClickType.PICKUP, player);
        if (first.equals(crafter.pattern().mode(0))) {
            helper.fail("Right-click did not cycle the template mode");
            return;
        }
        if (menu.slots.get(0).mayPickup(player) || menu.slots.get(0).getMaxStackSize() != 1
                || menu.slots.get(9).mayPickup(player) || menu.slots.get(9).getMaxStackSize() != 64
                || menu.slots.get(19).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Autocrafter ghost or output slot rules are wrong");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autocrafterSavesAndLoadsState(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AUTOCRAFTER.get());
        if (!(helper.getBlockEntity(CORE) instanceof AutocrafterEntity crafter)) {
            helper.fail("Missing autocrafter block entity");
            return;
        }
        crafter.setItem(0, new ItemStack(Items.OAK_PLANKS));
        crafter.setItem(1, new ItemStack(Items.OAK_PLANKS));
        crafter.setItem(3, new ItemStack(Items.OAK_PLANKS));
        crafter.setItem(4, new ItemStack(Items.OAK_PLANKS));
        crafter.pattern().initPatternSmart(helper.getLevel(), crafter.getItem(0), 0);
        crafter.pattern().nextMode(crafter.getItem(0), 0);
        String mode = crafter.pattern().mode(0);
        crafter.updateTemplateGrid();
        crafter.setPower(1234L);
        crafter.setItem(10, new ItemStack(Items.OAK_PLANKS, 3));
        var saved = crafter.saveWithFullMetadata();
        AutocrafterEntity restored = new AutocrafterEntity(core, helper.getLevel().getBlockState(core));
        restored.setLevel(helper.getLevel());
        restored.load(saved);
        if (restored.getPower() != 1234L || restored.recipeCount() != crafter.recipeCount()
                || !restored.getItem(0).is(Items.OAK_PLANKS) || !restored.getItem(10).is(Items.OAK_PLANKS)
                || restored.getItem(10).getCount() != 3 || mode == null || !mode.equals(restored.pattern().mode(0))) {
            helper.fail("Autocrafter state did not survive save and load");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressFootprintRotatesOntoZAxis(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.getLevel().setBlockAndUpdate(core, AmmoPressRegistration.AMMO_PRESS.get().defaultBlockState()
                .setValue(AmmoPressBlock.ALONG_Z, true));
        AmmoPressBlock.createParts(helper.getLevel(), core, true);
        for (int part = 0; part < AmmoPressPartBlock.PART_COUNT; part++) {
            int[] offset = AmmoPressPartBlock.OFFSETS_Z[part];
            BlockPos pos = core.offset(offset[0], offset[1], offset[2]);
            if (!helper.getLevel().getBlockState(pos).is(AmmoPressRegistration.AMMO_PRESS_PART.get())) {
                helper.fail("Ammo press Z-axis part is missing at " + offset[0] + "," + offset[1] + "," + offset[2]);
                return;
            }
        }
        if (helper.getLevel().getBlockState(core.offset(-1, 0, 0)).is(AmmoPressRegistration.AMMO_PRESS_PART.get())) {
            helper.fail("Ammo press kept the X-axis footprint while placed along Z");
            return;
        }
        int[] centre = AmmoPressPartBlock.offset(3, true);
        if (helper.getLevel().getBlockState(core.offset(centre[0], centre[1], centre[2])).getValue(AmmoPressPartBlock.ALONG_Z) != true) {
            helper.fail("Ammo press part did not store the along_z state");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ammoPressSavesAndLoadsState(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, AmmoPressRegistration.AMMO_PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof AmmoPressEntity press)) {
            helper.fail("Missing ammo press block entity");
            return;
        }
        press.selectedRecipe = AmmoPressRecipes.indexOf("ammo_nuke_tots");
        press.setItem(1, new ItemStack(hbm("nugget_pu239"), 2));
        press.setItem(4, new ItemStack(hbm("ball_tatb"), 2));
        press.setItem(7, new ItemStack(HbmPort.PLATE_STEEL.get(), 4));
        var saved = press.saveWithFullMetadata();
        AmmoPressEntity restored = new AmmoPressEntity(core, helper.getLevel().getBlockState(core));
        restored.load(saved);
        if (restored.selectedRecipe != press.selectedRecipe || !restored.getItem(1).is(hbm("nugget_pu239"))
                || restored.getItem(1).getCount() != 2 || !restored.getItem(4).is(hbm("ball_tatb"))
                || !restored.getItem(7).is(HbmPort.PLATE_STEEL.get()) || restored.getItem(7).getCount() != 4) {
            helper.fail("Ammo press state did not survive save and load");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autocrafterDropsOnlyRecipeAndBufferSlots(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(EXTRA);
        helper.setBlock(EXTRA, AmmoPressRegistration.AUTOCRAFTER.get());
        if (!(helper.getBlockEntity(EXTRA) instanceof AutocrafterEntity crafter)) {
            helper.fail("Missing autocrafter block entity");
            return;
        }
        crafter.setItem(0, new ItemStack(Items.IRON_INGOT));
        crafter.setItem(9, new ItemStack(Items.GOLD_INGOT));
        crafter.setItem(10, new ItemStack(Items.DIAMOND));
        crafter.setItem(19, new ItemStack(Items.EMERALD));
        crafter.setItem(20, new ItemStack(Items.COAL));
        helper.getLevel().destroyBlock(core, true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4));
        boolean diamond = drops.stream().anyMatch(entity -> entity.getItem().is(Items.DIAMOND));
        boolean emerald = drops.stream().anyMatch(entity -> entity.getItem().is(Items.EMERALD));
        boolean coal = drops.stream().anyMatch(entity -> entity.getItem().is(Items.COAL));
        boolean iron = drops.stream().anyMatch(entity -> entity.getItem().is(Items.IRON_INGOT));
        boolean gold = drops.stream().anyMatch(entity -> entity.getItem().is(Items.GOLD_INGOT));
        boolean machine = drops.stream().anyMatch(entity -> entity.getItem().is(AmmoPressRegistration.AUTOCRAFTER_ITEM.get()));
        if (!diamond || !emerald || !coal || iron || gold || !machine) {
            helper.fail("Autocrafter break drops do not match the original slots 10..20 rule");
            return;
        }
        helper.succeed();
    }

    private static Item hbm(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        if (item == null) throw new IllegalStateException("Missing item " + id);
        return item;
    }

    private static void fillAmmoPressTemplate(AutocrafterEntity crafter) {
        crafter.setItem(0, new ItemStack(Items.IRON_INGOT));
        crafter.setItem(1, new ItemStack(Items.PISTON));
        crafter.setItem(2, new ItemStack(Items.IRON_INGOT));
        crafter.setItem(3, new ItemStack(Items.COPPER_INGOT));
        crafter.setItem(5, new ItemStack(Items.COPPER_INGOT));
        crafter.setItem(6, new ItemStack(Items.STONE));
        crafter.setItem(7, new ItemStack(Items.STONE));
        crafter.setItem(8, new ItemStack(Items.STONE));
    }

    private static void fillAmmoPressGrid(AutocrafterEntity crafter) {
        for (int slot = 10; slot < 19; slot++) crafter.setItem(slot, crafter.getItem(slot - 10).copy());
    }
}
