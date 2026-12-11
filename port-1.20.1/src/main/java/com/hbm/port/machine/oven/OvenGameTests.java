package com.hbm.port.machine.oven;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.ashpit.AshType;
import com.hbm.port.machine.ashpit.AshpitEntity;
import com.hbm.port.machine.ashpit.AshpitMenu;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxLayout;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.firebox.HeaterOvenEntity;
import com.hbm.port.machine.firebox.HeaterOvenMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OvenGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);
    private static final BlockPos UPPER = new BlockPos(1, 4, 1);

    @GameTest(template = "empty")
    public static void heaterOvenPullsHeatAtHalfEfficiencyAndClamps(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, OvenRegistration.HEATER_OVEN.get());
        HeaterOvenEntity oven = (HeaterOvenEntity) helper.getBlockEntity(ANCHOR);
        helper.setBlock(ANCHOR.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity source = (FireboxEntity) helper.getBlockEntity(ANCHOR.below());
        if (oven == null || source == null) { helper.fail("Missing block entities"); return; }

        // Keep the firebox tick busy so the idle decay does not alter the pulled amount.
        oven.burnTime = 100;
        source.heatEnergy = 1000;
        tick(helper, core, oven);
        if (oven.heatEnergy != 500 || source.heatEnergy != 0) {
            helper.fail("Heat pull is not 50%: oven " + oven.heatEnergy + ", source " + source.heatEnergy);
            return;
        }

        oven.heatEnergy = 499_800;
        oven.burnTime = 100;
        source.heatEnergy = 1000;
        tick(helper, core, oven);
        if (oven.heatEnergy != 499_900 || source.heatEnergy != 800) {
            helper.fail("Heat pull did not clamp to the remaining capacity: oven " + oven.heatEnergy + ", source " + source.heatEnergy);
            return;
        }

        oven.heatEnergy = 500_000;
        oven.burnTime = 100;
        source.heatEnergy = 1000;
        tick(helper, core, oven);
        if (oven.heatEnergy != 500_000 || source.heatEnergy != 1000) {
            helper.fail("Full heater oven still pulled heat: oven " + oven.heatEnergy + ", source " + source.heatEnergy);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heaterOvenUsesOriginalBurnValues(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, OvenRegistration.HEATER_OVEN.get());
        HeaterOvenEntity oven = (HeaterOvenEntity) helper.getBlockEntity(ANCHOR);
        if (oven == null) { helper.fail("Missing heater oven block entity"); return; }

        if (oven.getBaseHeat() != 500 || oven.getTimeMult() != 0.125D || oven.getMaxHeat() != 500_000) {
            helper.fail("Heater oven base heat, time multiplier or capacity is wrong");
            return;
        }
        ItemStack coal = new ItemStack(Items.COAL);
        if (oven.getModule().getBurnTime(coal) != 2000 || oven.getModule().getBurnHeat(500, coal) != 1000) {
            helper.fail("Heater oven burn module does not produce 2000TU and 1000HU/t for coal");
            return;
        }

        oven.setItem(FireboxEntity.SLOT_FUEL_A, coal);
        tick(helper, core, oven);
        if (oven.maxBurnTime != 250 || oven.burnTime != 250 || oven.burnHeat != 1000 || oven.heatEnergy != 1000) {
            helper.fail("Coal did not burn for 250 ticks at 1000HU/t: " + oven.maxBurnTime + "/" + oven.burnTime + "/" + oven.burnHeat + "/" + oven.heatEnergy);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ashpitCountersProduceAshAtThresholds(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, OvenRegistration.ASHPIT.get());
        AshpitEntity pit = (AshpitEntity) helper.getBlockEntity(ANCHOR);
        if (pit == null) { helper.fail("Missing ashpit block entity"); return; }

        if (AshpitEntity.THRESHOLD_WOOD != 2000 || AshpitEntity.THRESHOLD_COAL != 2000 || AshpitEntity.THRESHOLD_MISC != 2000
                || AshpitEntity.THRESHOLD_FLY != 2000 || AshpitEntity.THRESHOLD_SOOT != 8000) {
            helper.fail("Ash threshold values changed");
            return;
        }

        pit.ashLevelWood = 1999;
        tick(helper, core, pit);
        if (!pit.getItem(0).isEmpty()) { helper.fail("Ash was produced below the threshold"); return; }
        pit.ashLevelWood = 2000;
        tick(helper, core, pit);
        if (!pit.getItem(0).is(HbmPort.ASH_WOOD.get()) || pit.ashLevelWood != 0) {
            helper.fail("Wood ash was not produced at 2000");
            return;
        }

        pit.ashLevelCoal = 2000;
        tick(helper, core, pit);
        pit.ashLevelMisc = 2000;
        tick(helper, core, pit);
        pit.ashLevelFly = 2000;
        tick(helper, core, pit);
        pit.ashLevelSoot = 7999;
        tick(helper, core, pit);
        if (!pit.getItem(4).isEmpty()) { helper.fail("Soot ash was produced below 8000"); return; }
        pit.ashLevelSoot = 8000;
        tick(helper, core, pit);

        if (!pit.getItem(1).is(HbmPort.ASH_COAL.get()) || !pit.getItem(2).is(HbmPort.ASH_MISC.get())
                || !pit.getItem(3).is(OvenRegistration.ASH_FLY.get()) || !pit.getItem(4).is(OvenRegistration.ASH_SOOT.get())) {
            helper.fail("One of coal/misc/fly/soot ash did not reach its slot");
            return;
        }
        if (!pit.isFull) { helper.fail("Ashpit did not become full"); return; }

        pit.ashLevelWood = 2000;
        tick(helper, core, pit);
        if (pit.getItem(0).getCount() != 2 || pit.ashLevelWood != 0) {
            helper.fail("Matching wood ash stack did not grow");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ashpitDoesNotOverfillAndKeepsCounters(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, OvenRegistration.ASHPIT.get());
        AshpitEntity pit = (AshpitEntity) helper.getBlockEntity(ANCHOR);
        if (pit == null) { helper.fail("Missing ashpit block entity"); return; }
        for (int i = 0; i < AshpitEntity.SLOT_COUNT; i++) pit.setItem(i, new ItemStack(Items.DIRT));

        pit.ashLevelCoal = 2000;
        tick(helper, core, pit);
        if (pit.ashLevelCoal != 2000) { helper.fail("Counter was consumed without an output slot"); return; }
        for (int i = 0; i < AshpitEntity.SLOT_COUNT; i++) {
            if (!pit.getItem(i).is(Items.DIRT) || pit.getItem(i).getCount() != 1) { helper.fail("Output slots were overwritten"); return; }
        }
        if (!pit.isFull) { helper.fail("Ashpit with five occupied slots is not full"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ashpitSaveAndLoadRestoresCounters(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, OvenRegistration.ASHPIT.get());
        AshpitEntity pit = (AshpitEntity) helper.getBlockEntity(ANCHOR);
        if (pit == null) { helper.fail("Missing ashpit block entity"); return; }
        pit.ashLevelWood = 11;
        pit.ashLevelCoal = 22;
        pit.ashLevelMisc = 33;
        pit.ashLevelFly = 44;
        pit.ashLevelSoot = 55;
        pit.setItem(0, new ItemStack(HbmPort.ASH_WOOD.get(), 3));

        CompoundTag tag = pit.saveWithFullMetadata();
        AshpitEntity restored = new AshpitEntity(core, helper.getLevel().getBlockState(core));
        restored.load(tag);
        if (restored.ashLevelWood != 11 || restored.ashLevelCoal != 22 || restored.ashLevelMisc != 33
                || restored.ashLevelFly != 44 || restored.ashLevelSoot != 55) {
            helper.fail("Ash counters did not survive save and reload");
            return;
        }
        if (!restored.getItem(0).is(HbmPort.ASH_WOOD.get()) || restored.getItem(0).getCount() != 3) {
            helper.fail("Ash inventory did not survive save and reload");
            return;
        }
        AshpitEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), restored);
        if (!restored.isFull) { helper.fail("Reloaded ashpit did not recompute isFull"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fireboxFeedsAshpitBelowForCoalWoodAndMisc(GameTestHelper helper) {
        BlockPos fireboxPos = helper.absolutePos(UPPER);
        helper.setBlock(UPPER, FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(UPPER);
        helper.setBlock(UPPER.below(), OvenRegistration.ASHPIT.get());
        AshpitEntity pit = (AshpitEntity) helper.getBlockEntity(UPPER.below());
        if (firebox == null || pit == null) { helper.fail("Missing block entities"); return; }

        requireAsh(helper, new ItemStack(Items.COAL), AshType.COAL, "coal");
        requireAsh(helper, new ItemStack(Items.OAK_LOG), AshType.WOOD, "oak log");
        requireAsh(helper, new ItemStack(Items.CHARCOAL), AshType.WOOD, "charcoal");
        requireAsh(helper, new ItemStack(Items.BLAZE_ROD), AshType.MISC, "blaze rod");

        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.COAL));
        firebox.burnTime = 0;
        FireboxEntity.serverTick(helper.getLevel(), fireboxPos, helper.getLevel().getBlockState(fireboxPos), firebox);
        if (pit.ashLevelCoal != 2000) { helper.fail("Coal fuel added " + pit.ashLevelCoal + " instead of 2000 to the coal counter"); return; }

        pit.ashLevelCoal = 0;
        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.OAK_LOG));
        firebox.burnTime = 0;
        FireboxEntity.serverTick(helper.getLevel(), fireboxPos, helper.getLevel().getBlockState(fireboxPos), firebox);
        if (pit.ashLevelWood != 300) { helper.fail("Oak log fuel added " + pit.ashLevelWood + " instead of 300 to the wood counter"); return; }

        pit.ashLevelWood = 0;
        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.CHARCOAL));
        firebox.burnTime = 0;
        FireboxEntity.serverTick(helper.getLevel(), fireboxPos, helper.getLevel().getBlockState(fireboxPos), firebox);
        if (pit.ashLevelWood != 1600) { helper.fail("Charcoal fuel added " + pit.ashLevelWood + " instead of 1600 to the wood counter"); return; }

        pit.ashLevelWood = 0;
        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.BLAZE_ROD));
        firebox.burnTime = 0;
        FireboxEntity.serverTick(helper.getLevel(), fireboxPos, helper.getLevel().getBlockState(fireboxPos), firebox);
        if (pit.ashLevelMisc != 2400) { helper.fail("Blaze rod fuel added " + pit.ashLevelMisc + " instead of 2400 to the misc counter"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bothMultiblocksPlaceAndDismantle(GameTestHelper helper) {
        if (!placeAndCheck(helper, OvenRegistration.HEATER_OVEN_ITEM.get(), OvenRegistration.HEATER_OVEN.get(), OvenRegistration.HEATER_OVEN_ITEM.get(), "heater oven")) return;
        if (!placeAndCheck(helper, OvenRegistration.ASHPIT_ITEM.get(), OvenRegistration.ASHPIT.get(), OvenRegistration.ASHPIT_ITEM.get(), "ash pit")) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilRecipesMatchTheOriginal(GameTestHelper helper) {
        List<AnvilConstructionRecipe> recipes = AnvilRecipes.getConstruction();

        AnvilConstructionRecipe oven = find(recipes, OvenRegistration.HEATER_OVEN_ITEM.get());
        if (oven == null || oven.tierLower != 2 || oven.input.size() != 3) {
            helper.fail("Heater oven construction recipe is missing, has the wrong tier or ingredient count");
            return;
        }
        requireIngredient(helper, oven, new ItemStack(HbmPort.INGOT_FIREBRICK.get()), 16, "firebricks");
        requireIngredient(helper, oven, new ItemStack(HbmPort.PLATE_STEEL.get()), 4, "steel plates");
        requireIngredient(helper, oven, new ItemStack(HbmPort.INGOT_COPPER.get()), 8, "copper ingots");

        AnvilConstructionRecipe pit = find(recipes, OvenRegistration.ASHPIT_ITEM.get());
        if (pit == null || pit.tierLower != 2 || pit.input.size() != 3) {
            helper.fail("Ash pit construction recipe is missing, has the wrong tier or ingredient count");
            return;
        }
        requireIngredient(helper, pit, new ItemStack(Items.STONE), 8, "stone");
        requireIngredient(helper, pit, new ItemStack(HbmPort.PLATE_STEEL.get()), 2, "steel plates");
        requireIngredient(helper, pit, new ItemStack(Items.IRON_INGOT), 4, "iron ingots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepOriginalSlots(GameTestHelper helper) {
        helper.setBlock(ANCHOR, OvenRegistration.HEATER_OVEN.get());
        HeaterOvenEntity oven = (HeaterOvenEntity) helper.getBlockEntity(ANCHOR);
        helper.setBlock(UPPER, OvenRegistration.ASHPIT.get());
        AshpitEntity pit = (AshpitEntity) helper.getBlockEntity(UPPER);
        if (oven == null || pit == null) { helper.fail("Missing block entities"); return; }
        Player player = helper.makeMockPlayer();

        HeaterOvenMenu ovenMenu = new HeaterOvenMenu(0, player.getInventory(), oven, oven.data());
        if (ovenMenu.slots.size() != 38) { helper.fail("Heater oven menu has " + ovenMenu.slots.size() + " slots instead of 38"); return; }
        int[][] ovenExpected = {{44, 27}, {62, 27}, {8, 86}, {8, 144}, {152, 144}};
        int[] ovenIndexes = {0, 1, 2, 29, 37};
        for (int i = 0; i < ovenExpected.length; i++) {
            if (ovenMenu.getSlot(ovenIndexes[i]).x != ovenExpected[i][0] || ovenMenu.getSlot(ovenIndexes[i]).y != ovenExpected[i][1]) {
                helper.fail("Heater oven slot " + ovenIndexes[i] + " is at the wrong position");
                return;
            }
        }
        if (!ovenMenu.getSlot(0).mayPlace(new ItemStack(Items.COAL)) || ovenMenu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Heater oven fuel validation does not follow the burn module");
            return;
        }
        oven.heatEnergy = 499_999;
        oven.burnTime = 250;
        oven.maxBurnTime = 250;
        if (ovenMenu.maxHeat() != 500_000 || ovenMenu.heat() != 499_999 || ovenMenu.burnTime() != 250) {
            helper.fail("Heater oven menu data did not reconstruct its values");
            return;
        }
        ovenMenu.removed(player);

        AshpitMenu pitMenu = new AshpitMenu(0, player.getInventory(), pit);
        if (pitMenu.slots.size() != 41) { helper.fail("Ash pit menu has " + pitMenu.slots.size() + " slots instead of 41"); return; }
        for (int i = 0; i < AshpitEntity.SLOT_COUNT; i++) {
            if (pitMenu.getSlot(i).x != 44 + i * 18 || pitMenu.getSlot(i).y != 27) {
                helper.fail("Ash pit output slot " + i + " is at the wrong position");
                return;
            }
            if (pitMenu.getSlot(i).mayPlace(new ItemStack(HbmPort.ASH_WOOD.get()))) {
                helper.fail("Ash pit output slot " + i + " accepted an item");
                return;
            }
        }
        int[][] pitExpected = {{8, 86}, {8, 144}, {152, 144}};
        int[] pitIndexes = {5, 32, 40};
        for (int i = 0; i < pitExpected.length; i++) {
            if (pitMenu.getSlot(pitIndexes[i]).x != pitExpected[i][0] || pitMenu.getSlot(pitIndexes[i]).y != pitExpected[i][1]) {
                helper.fail("Ash pit player slot " + pitIndexes[i] + " is at the wrong position");
                return;
            }
        }
        if (pit.playersUsing() != 1) { helper.fail("Opening the ash pit menu did not increment playersUsing"); return; }
        pitMenu.removed(player);
        if (pit.playersUsing() != 0) { helper.fail("Closing the ash pit menu did not decrement playersUsing"); return; }
        helper.succeed();
    }

    private static boolean placeAndCheck(GameTestHelper helper, Item item, net.minecraft.world.level.block.Block coreBlock, Item dropItem, String name) {
        Player player = helper.makeMockPlayer();
        player.setYRot(180F);
        player.setYHeadRot(180F);
        BlockPos core = helper.absolutePos(ANCHOR);
        if (!((OvenBlockItem) item).place(placementContext(player, core.relative(Direction.SOUTH), item)).consumesAction()) {
            helper.fail("Placement failed for the " + name);
            return false;
        }
        if (!helper.getLevel().getBlockState(core).is(coreBlock)) { helper.fail("Missing " + name + " core"); return false; }
        for (BlockPos pos : FireboxLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = helper.getLevel().getBlockState(pos);
            if (!part.is(OvenRegistration.OVEN_PART.get()) || !OvenPartBlock.core(pos, part).equals(core)) {
                helper.fail("Missing " + name + " part at " + pos);
                return false;
            }
        }

        helper.getLevel().destroyBlock(core.relative(Direction.WEST), false);
        for (BlockPos pos : FireboxLayout.occupiedPositions(core)) {
            if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail(name + " survived the removal of a part"); return false; }
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4),
                entity -> entity.getItem().is(dropItem));
        int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (drops.size() != 1 || count != 1) {
            helper.fail("Expected exactly one " + name + " drop, got " + drops.size() + " stacks / " + count + " items");
            return false;
        }
        for (ItemEntity drop : drops) drop.discard();
        return true;
    }

    private static void requireAsh(GameTestHelper helper, ItemStack fuel, AshType expected, String name) {
        if (FireboxEntity.getAshFromFuel(fuel) != expected) helper.fail(name + " is classified as " + FireboxEntity.getAshFromFuel(fuel) + " instead of " + expected);
    }

    private static AnvilConstructionRecipe find(List<AnvilConstructionRecipe> recipes, Item item) {
        for (AnvilConstructionRecipe recipe : recipes) {
            if (recipe.getDisplay().is(item)) return recipe;
        }
        return null;
    }

    private static void requireIngredient(GameTestHelper helper, AnvilConstructionRecipe recipe, ItemStack sample, int count, String name) {
        for (AnvilIngredient ingredient : recipe.input) {
            if (ingredient.stacksize == count && ingredient.matches(sample)) return;
        }
        helper.fail("Construction recipe is missing " + count + " x " + name);
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos, Item item) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void tick(GameTestHelper helper, BlockPos pos, HeaterOvenEntity oven) {
        HeaterOvenEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), oven);
    }

    private static void tick(GameTestHelper helper, BlockPos pos, AshpitEntity pit) {
        AshpitEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), pit);
    }
}
