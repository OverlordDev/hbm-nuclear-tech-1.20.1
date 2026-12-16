package com.hbm.port.machine.silex;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.material.waste.WasteRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the SILEX: registration, the original 3 x 3 x 3 volume with its two lateral
 * fluid ports, the complete ported/skipped recipe accounting, the exact uranium, plutonium, lapis
 * and long-waste recipes, the fluid and dust translations, the PEROXIDE loading, the laser gate,
 * the original progress-speed formula, the output/queue behaviour, the menu and the NBT keys.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SilexGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final Direction FACING = Direction.SOUTH;

    @GameTest(template = "empty")
    public static void buildsTheOriginalVolumeAndLateralPorts(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }

        if (!java.util.Arrays.equals(SilexLayout.dimensions(), new int[]{2, 0, 1, 1, 1, 1}) || SilexLayout.offset() != 1) {
            helper.fail("Dimensions/offset do not match the original {2,0,1,1,1,1}/1"); return;
        }
        List<BlockPos> cells = SilexLayout.occupiedPositions(CORE, FACING);
        if (cells.size() != 27) { helper.fail("The volume is not the original 27 cells"); return; }
        for (BlockPos pos : cells) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(SilexRegistration.MACHINE_SILEX.get())) { helper.fail("Core missing"); return; }
                continue;
            }
            if (!state.is(SilexRegistration.MACHINE_SILEX_PART.get())) { helper.fail("Part missing at " + pos + " (found " + state + ")"); return; }
            if (!SilexPartBlock.core(helper.absolutePos(pos), state).equals(helper.absolutePos(CORE))) {
                helper.fail("Part at " + pos + " does not resolve to the core"); return;
            }
        }

        List<SilexLayout.Port> ports = SilexLayout.ports(CORE, FACING);
        if (ports.size() != 2) { helper.fail("Expected the two original ports"); return; }
        Direction lateral = FACING.getClockWise();
        if (!ports.get(0).pos().equals(CORE.relative(lateral).above(1)) || ports.get(0).side() != lateral
                || !ports.get(1).pos().equals(CORE.relative(lateral, -1).above(1))
                || ports.get(1).side() != lateral.getOpposite()) {
            helper.fail("The lateral ports are not the original {1,1,0}/{ -1,1,0} cells"); return;
        }
        if (!silex.canConnect(HbmFluids.PEROXIDE, lateral) || !silex.canConnect(HbmFluids.UF6, lateral.getOpposite())) {
            helper.fail("The lateral ports refuse fluids"); return;
        }
        if (silex.canConnect(HbmFluids.PEROXIDE, FACING) || silex.canConnect(HbmFluids.PEROXIDE, Direction.UP)
                || silex.canConnect(HbmFluids.PEROXIDE, FACING.getOpposite())) {
            helper.fail("The SILEX accepted a fluid from a non-port side"); return;
        }
        if (silex.getContainerSize() != 11 || silex.tank.getMaxFill() != 16_000) {
            helper.fail("Expected 11 slots and the 16,000 mB PEROXIDE tank"); return;
        }
        if (silex.tank.getTankType() != HbmFluids.PEROXIDE) { helper.fail("The tank is not PEROXIDE"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : cells) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeTableAccountsForEveryOriginalEntry(GameTestHelper helper) {
        if (SilexRecipes.ORIGINAL_RECIPES != 295 || SilexRecipes.ENUMERATED_RECIPES != 40
                || SilexRecipes.RBMK_RECIPES != 255 || SilexRecipes.RBMK_ENTRIES != 51
                || SilexRecipes.RBMK_DAMAGE_STATES != 5) {
            helper.fail("The original recipe counts changed"); return;
        }
        // A later material slice registered the powders, dust and nuggets this table resolves, so
        // coverage rose from the nine recipes of the first SILEX pass to twenty-eight. The plain-item
        // batch then registered fallout, powder_boron, ingot_australium and crystal_schraranium,
        // which the table already referenced, so coverage reached thirty-two. The fluid-table slice
        // registered DEATH, VITRIOL and REDMUD, which activates their three fluid recipes; FULLERENE
        // waited for powder_ash_fullerene, so coverage was thirty-five. The oreproc2 slice registered
        // ingot_schraranium, nugget_euphemium and ash_fullerene, which activates the schraranium
        // ingot recipe, both schrabidium waste recipes and the FULLERENE fluid recipe, bringing
        // coverage to thirty-nine. The rbmkpellet1 slice registers all 32 pellet families and ports
        // all 255 original pellet recipes (51 entries x 5 damage states): coverage is now 294 of
        // 295, with only the ore_tikite block row left skipped.
        if (SilexRecipes.portedCount() != 294) {
            helper.fail("Expected 294 active recipes, got " + SilexRecipes.portedCount()); return;
        }
        if (SilexRecipes.examinedCount() != 295) {
            helper.fail("Expected 295 examined recipes, got " + SilexRecipes.examinedCount()); return;
        }
        if (SilexRecipes.skippedCount() != 1) {
            helper.fail("Expected 1 skipped recipe, got " + SilexRecipes.skippedCount()); return;
        }
        var reasons = SilexRecipes.skippedReasons();
        if (reasons.size() != 1 || reasons.getOrDefault("missing ore_tikite block", 0) != 1) {
            helper.fail("The only skip reason must be the missing ore_tikite block: " + reasons); return;
        }
        if (SilexRecipes.entries().size() != 294) { helper.fail("The entry list is not the 294 active recipes"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void exactRecipesMatchTheOriginal(GameTestHelper helper) {
        ItemStack uranium = new ItemStack(NuclearMaterials.item("ingot_uranium"));
        SilexRecipes.SilexRecipe uraniumRecipe = SilexRecipes.getOutput(uranium);
        if (uraniumRecipe == null) { helper.fail("The uranium recipe is missing"); return; }
        if (uraniumRecipe.fluidProduced != 900 || uraniumRecipe.fluidConsumed != 100
                || uraniumRecipe.laserStrength != FelWavelength.VISIBLE || uraniumRecipe.outputs.size() != 2
                || uraniumRecipe.totalWeight() != 12) {
            helper.fail("The uranium recipe values changed"); return;
        }
        if (!uraniumRecipe.outputs.get(0).stack().is(NuclearMaterials.item("nugget_u235"))
                || uraniumRecipe.outputs.get(0).weight() != 1
                || !uraniumRecipe.outputs.get(1).stack().is(NuclearMaterials.item("nugget_u238"))
                || uraniumRecipe.outputs.get(1).weight() != 11) {
            helper.fail("The uranium outputs changed"); return;
        }

        SilexRecipes.SilexRecipe plutoniumRecipe = SilexRecipes.getOutput(new ItemStack(NuclearMaterials.item("ingot_plutonium")));
        if (plutoniumRecipe == null || plutoniumRecipe.fluidProduced != 900 || plutoniumRecipe.fluidConsumed != 100
                || plutoniumRecipe.laserStrength != FelWavelength.VISIBLE || plutoniumRecipe.outputs.size() != 3
                || plutoniumRecipe.outputs.get(0).weight() != 3 || plutoniumRecipe.outputs.get(1).weight() != 4
                || plutoniumRecipe.outputs.get(2).weight() != 2) {
            helper.fail("The plutonium recipe values changed"); return;
        }

        SilexRecipes.SilexRecipe mixRecipe = SilexRecipes.getOutput(new ItemStack(NuclearMaterials.item("ingot_pu_mix")));
        if (mixRecipe == null || mixRecipe.outputs.size() != 2 || mixRecipe.outputs.get(0).weight() != 6
                || mixRecipe.outputs.get(1).weight() != 3) {
            helper.fail("The plutonium mix recipe changed"); return;
        }
        SilexRecipes.SilexRecipe americiumRecipe = SilexRecipes.getOutput(new ItemStack(NuclearMaterials.item("ingot_am_mix")));
        if (americiumRecipe == null || americiumRecipe.outputs.size() != 2 || americiumRecipe.outputs.get(0).weight() != 3
                || americiumRecipe.outputs.get(1).weight() != 6) {
            helper.fail("The americium mix recipe changed"); return;
        }

        SilexRecipes.SilexRecipe lapis = SilexRecipes.getOutput(new ItemStack(Items.LAPIS_LAZULI));
        if (lapis == null || lapis.fluidProduced != 100 || lapis.fluidConsumed != 100
                || lapis.laserStrength != FelWavelength.IR || lapis.outputs.size() != 3
                || !lapis.outputs.get(0).stack().is(com.hbm.port.HbmPort.SULFUR.get())
                || lapis.outputs.get(0).weight() != 4 || lapis.outputs.get(2).weight() != 3) {
            helper.fail("The original lapis recipe changed"); return;
        }

        SilexRecipes.SilexRecipe waste = SilexRecipes.getOutput(
                new ItemStack(WasteRegistration.LONG.get(com.hbm.port.material.waste.WasteLongClass.URANIUM235).get()));
        if (waste == null || waste.fluidProduced != 900 || waste.fluidConsumed != 100
                || waste.laserStrength != FelWavelength.IR || waste.outputs.size() != 4
                || waste.outputs.get(0).weight() != 20 || waste.outputs.get(1).weight() != 45
                || waste.outputs.get(2).weight() != 20 || waste.outputs.get(3).weight() != 15) {
            helper.fail("The long-lived uranium waste recipe changed"); return;
        }

        // The four tiny waste families use the original (produced / 900) * 100 rule.
        SilexRecipes.SilexRecipe tiny = SilexRecipes.getOutput(
                new ItemStack(WasteRegistration.LONG_TINY.get(com.hbm.port.material.waste.WasteLongClass.URANIUM235).get()));
        if (tiny == null || tiny.fluidProduced != 100 || tiny.fluidConsumed != 100
                || tiny.outputs.size() != 4 || tiny.totalWeight() != 100) {
            helper.fail("The tiny waste translation changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidAndDustTranslationsMatchTheOriginal(GameTestHelper helper) {
        SilexRecipes.SilexRecipe uranium = SilexRecipes.getOutput(new ItemStack(NuclearMaterials.item("ingot_uranium")));
        if (SilexRecipes.getOutputFluid(HbmFluids.UF6) == null || SilexRecipes.getOutputFluid(HbmFluids.UF6).fluidProduced != 900) {
            helper.fail("UF6 is not translated to the uranium recipe"); return;
        }
        if (SilexRecipes.getOutputFluid(HbmFluids.PUF6) == null
                || SilexRecipes.getOutputFluid(HbmFluids.PUF6).outputs.size() != 3) {
            helper.fail("PUF6 is not translated to the plutonium recipe"); return;
        }
        if (SilexRecipes.getOutputFluid(HbmFluids.PEROXIDE) != null || SilexRecipes.getOutputFluid(HbmFluids.NONE) != null) {
            helper.fail("A fluid without a recipe was accepted"); return;
        }
        if (!SilexRecipes.isProcessableFluid(HbmFluids.UF6) || SilexRecipes.isProcessableFluid(HbmFluids.PEROXIDE)) {
            helper.fail("The processable-fluid gate is wrong"); return;
        }
        SilexRecipes.SilexRecipe dust = SilexRecipes.getOutput(new ItemStack(NuclearMaterials.item("powder_uranium")));
        if (dust == null || dust != uranium) { helper.fail("Uranium dust did not translate to the ingot recipe"); return; }
        if (SilexRecipes.getOutput(new ItemStack(NuclearMaterials.item("powder_plutonium"))) == null) {
            helper.fail("Plutonium dust did not translate to the ingot recipe"); return;
        }
        if (SilexRecipes.getOutput(ItemStack.EMPTY) != null || SilexRecipes.getOutput(new ItemStack(Items.DIRT)) != null) {
            helper.fail("An unrelated item was accepted as SILEX input"); return;
        }
        if (SilexRecipes.progressSpeed(FelWavelength.VISIBLE, FelWavelength.VISIBLE) != 1
                || SilexRecipes.progressSpeed(FelWavelength.UV, FelWavelength.VISIBLE) != 2
                || SilexRecipes.progressSpeed(FelWavelength.GAMMA, FelWavelength.VISIBLE) != 4
                || SilexRecipes.progressSpeed(FelWavelength.DRX, FelWavelength.VISIBLE) != 8) {
            helper.fail("The progressSpeed formula changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peroxideLoadsTheInputAndProcessingMatchesTheOriginal(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }

        silex.tank.setFill(1_500);
        silex.setItem(SilexEntity.SLOT_INPUT, new ItemStack(NuclearMaterials.item("ingot_uranium")));
        for (int i = 0; i < 20; i++) silex.tick();
        if (silex.currentFill != 0 || !silex.getItem(SilexEntity.SLOT_INPUT).is(NuclearMaterials.item("ingot_uranium"))) {
            helper.fail("The input was loaded before the original 21st tick"); return;
        }
        silex.tick();
        if (silex.currentFill != 900 || silex.tank.getFill() != 600 || !silex.getItem(SilexEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("The 900 mB item load / 900 mB PEROXIDE cost is wrong: fill=" + silex.currentFill
                    + " tank=" + silex.tank.getFill()); return;
        }

        tickWithMode(silex, FelWavelength.VISIBLE, 99);
        if (silex.progress != 99 || silex.currentFill != 900) { helper.fail("VISIBLE did not progress at 1/tick"); return; }
        tickWithMode(silex, FelWavelength.VISIBLE, 1);
        if (silex.progress != 0 || silex.currentFill != 800) {
            helper.fail("A craft should consume 100 mB and reset progress: " + silex.currentFill + "/" + silex.progress); return;
        }
        if (silex.recipeIndex != SilexRecipes.PRIME) { helper.fail("recipeIndex did not advance by PRIME"); return; }
        if (!silex.getItem(SilexEntity.SLOT_QUEUE).is(NuclearMaterials.item("nugget_u235"))) {
            helper.fail("The first weighted pick was not U-235: " + silex.getItem(SilexEntity.SLOT_QUEUE)); return;
        }

        tickWithMode(silex, FelWavelength.VISIBLE, 100);
        if (silex.currentFill != 700 || !silex.getItem(SilexEntity.SLOT_QUEUE + 1).is(NuclearMaterials.item("nugget_u238"))) {
            helper.fail("The second weighted pick was not U-238 in the next queue slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void laserGateAndModeSpeedMatchTheOriginal(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.current = SilexKey.item(new ItemStack(NuclearMaterials.item("ingot_uranium")));
        silex.currentFill = 16_000;

        tickWithMode(silex, FelWavelength.IR, 1);
        if (silex.progress != 0) { helper.fail("IR processed a VISIBLE recipe"); return; }
        tickWithMode(silex, FelWavelength.NULL, 1);
        if (silex.progress != 0) { helper.fail("NULL processed a VISIBLE recipe"); return; }

        tickWithMode(silex, FelWavelength.UV, 49);
        if (silex.progress != 98) { helper.fail("UV did not progress at 2/tick: " + silex.progress); return; }
        tickWithMode(silex, FelWavelength.UV, 1);
        if (silex.progress != 0 || silex.currentFill != 15_900) { helper.fail("UV craft did not complete at 50 ticks"); return; }

        tickWithMode(silex, FelWavelength.GAMMA, 25);
        if (silex.progress != 0 || silex.currentFill != 15_800) {
            helper.fail("GAMMA did not complete in 25 ticks at 4/tick: " + silex.progress); return;
        }
        tickWithMode(silex, FelWavelength.DRX, 12);
        if (silex.progress != 96) { helper.fail("DRX did not progress at 8/tick: " + silex.progress); return; }
        tickWithMode(silex, FelWavelength.DRX, 1);
        if (silex.progress != 0 || silex.currentFill != 15_700) { helper.fail("DRX craft did not complete at 13 ticks"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noPeroxideOrNoModeMeansNoProgress(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.tank.setTankType(HbmFluids.WATER);
        silex.tank.setFill(16_000);
        silex.setItem(SilexEntity.SLOT_INPUT, new ItemStack(NuclearMaterials.item("ingot_uranium")));
        for (int i = 0; i < 30; i++) silex.tick();
        if (silex.currentFill != 0 || silex.current != null || silex.getItem(SilexEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("A non-PEROXIDE tank loaded the item input"); return;
        }

        silex.tank.setTankType(HbmFluids.PEROXIDE);
        silex.tank.setFill(900);
        for (int i = 0; i < 21; i++) silex.tick();
        if (silex.currentFill != 900) { helper.fail("PEROXIDE did not reload the buffer"); return; }
        for (int i = 0; i < 10; i++) silex.tick();
        if (silex.progress != 0 || silex.currentFill != 900) { helper.fail("The machine processed without a laser mode"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidInputFeedsTheBufferDirectly(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.tank.setTankType(HbmFluids.UF6);
        silex.tank.setFill(1_000);
        silex.tick();
        if (silex.current == null || !silex.current.isFluid() || silex.current.fluid() != HbmFluids.UF6
                || silex.currentFill != 50 || silex.tank.getFill() != 950) {
            helper.fail("The 50 mB/tick UF6 transfer is wrong: " + silex.currentFill); return;
        }
        for (int i = 0; i < 19; i++) silex.tick();
        if (silex.currentFill != 1_000 || silex.tank.getFill() != 0) { helper.fail("UF6 did not fill the 1,000 mB buffer"); return; }

        silex.currentFill = 1_000;
        tickWithMode(silex, FelWavelength.VISIBLE, 100);
        if (silex.currentFill != 900 || silex.getItem(SilexEntity.SLOT_QUEUE).isEmpty()) {
            helper.fail("The UF6 buffer did not process into the uranium outputs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outputFillsAndQueueBlocksFurtherCrafts(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.current = SilexKey.item(new ItemStack(NuclearMaterials.item("ingot_uranium")));
        silex.currentFill = 16_000;
        silex.progress = 99;
        tickWithMode(silex, FelWavelength.VISIBLE, 1);
        if (silex.progress != 0 || !silex.getItem(SilexEntity.SLOT_QUEUE).is(NuclearMaterials.item("nugget_u235"))) {
            helper.fail("The first craft did not dequeue into slot 5"); return;
        }
        silex.currentFill = 16_000;
        silex.progress = 99;
        tickWithMode(silex, FelWavelength.VISIBLE, 1);
        if (silex.progress != 0 || silex.currentFill != 15_900) { helper.fail("The second craft did not complete"); return; }
        if (silex.getItem(SilexEntity.SLOT_QUEUE).getCount() != 1
                || silex.getItem(SilexEntity.SLOT_QUEUE + 1).getCount() != 1) {
            helper.fail("The second output did not use the next queue slot"); return;
        }

        for (int i = 0; i < 4; i++) {
            silex.currentFill = 16_000;
            silex.progress = 99;
            tickWithMode(silex, FelWavelength.VISIBLE, 1);
        }
        // The deterministic PRIME stepping picks U-235 only for cursor 0, so five of the six crafts
        // produce U-238 and merge into the second queue slot.
        if (silex.getItem(SilexEntity.SLOT_QUEUE).getCount() != 1
                || silex.getItem(SilexEntity.SLOT_QUEUE + 1).getCount() != 5
                || silex.recipeIndex != 6 * SilexRecipes.PRIME) {
            helper.fail("Repeated picks did not merge into the existing queue stacks: slot5="
                    + silex.getItem(SilexEntity.SLOT_QUEUE) + " slot6=" + silex.getItem(SilexEntity.SLOT_QUEUE + 1)
                    + " index=" + silex.recipeIndex); return;
        }

        // Block every queue slot with a full, unrelated stack: the next craft cannot dequeue.
        for (int i = SilexEntity.SLOT_QUEUE; i < SilexEntity.SLOT_QUEUE + SilexEntity.QUEUE_SLOTS; i++) {
            silex.setItem(i, new ItemStack(Items.DIRT, 64));
        }
        silex.currentFill = 16_000;
        silex.progress = 99;
        tickWithMode(silex, FelWavelength.VISIBLE, 1);
        if (silex.getItem(SilexEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The output slot did not hold the blocked craft"); return; }
        int fill = silex.currentFill;
        silex.progress = 99;
        tickWithMode(silex, FelWavelength.VISIBLE, 1);
        if (silex.currentFill != fill || silex.progress != 0) { helper.fail("A craft ran with the output slot occupied"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndVoidButton(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        var player = helper.makeMockPlayer();
        SilexMenu menu = new SilexMenu(0, player.getInventory(), silex, silex.data());
        if (menu.slots.size() != 11 + 36) { helper.fail("Expected 11 machine slots and 36 player slots"); return; }
        if (menu.getSlot(0).x != 80 || menu.getSlot(0).y != 12 || menu.getSlot(4).x != 116 || menu.getSlot(4).y != 90) {
            helper.fail("The original slot coordinates changed"); return;
        }
        if (menu.getSlot(4).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("An output slot accepts items"); return; }
        if (!menu.getSlot(0).mayPlace(new ItemStack(NuclearMaterials.item("ingot_uranium")))) {
            helper.fail("The input slot refused a recipe item"); return;
        }
        // The original container uses plain Slots, so manual placement is unrestricted; the recipe
        // gate is the tile's isItemValidForSlot used by automation.
        if (silex.canPlaceItem(SilexEntity.SLOT_INPUT, new ItemStack(Items.DIRT))) {
            helper.fail("The input slot accepted a non-recipe item through the container gate"); return;
        }
        if (!silex.canPlaceItem(SilexEntity.SLOT_INPUT, new ItemStack(NuclearMaterials.item("ingot_uranium")))) {
            helper.fail("The container gate refused a recipe item"); return;
        }
        silex.currentFill = 900;
        if (!menu.clickMenuButton(player, 0) || silex.currentFill != 0 || silex.current != null) {
            helper.fail("The void button did not clear the buffer"); return;
        }
        if (menu.clickMenuButton(player, 7)) { helper.fail("An unknown button id was accepted"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtRoundTripKeepsTankBufferAndRecipeIndex(GameTestHelper helper) {
        SilexEntity silex = buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.tank.setFill(12_345);
        silex.current = SilexKey.item(new ItemStack(NuclearMaterials.item("ingot_uranium")));
        silex.currentFill = 4_321;
        silex.progress = 55;
        silex.recipeIndex = 274;
        silex.mode = FelWavelength.UV;

        CompoundTag tag = silex.saveWithoutMetadata();
        if (tag.getInt("fill") != 4_321 || tag.getInt("recipeIndex") != 274 || !"UV".equals(tag.getString("mode"))) {
            helper.fail("The original NBT keys were not written"); return;
        }
        if (!"hbm:ingot_uranium".equals(tag.getString("item"))) {
            helper.fail("The input buffer item id was not written"); return;
        }

        SilexEntity loaded = new SilexEntity(helper.absolutePos(CORE).offset(30, 0, 0), silex.getBlockState());
        loaded.load(tag);
        if (loaded.tank.getFill() != 12_345 || loaded.tank.getTankType() != HbmFluids.PEROXIDE
                || loaded.currentFill != 4_321 || loaded.recipeIndex != 274 || loaded.mode != FelWavelength.UV) {
            helper.fail("NBT did not restore the SILEX state"); return;
        }
        if (loaded.current == null || loaded.current.isFluid()
                || !loaded.current.stack().is(NuclearMaterials.item("ingot_uranium"))) {
            helper.fail("NBT did not restore the item input buffer"); return;
        }

        silex.current = SilexKey.fluid(HbmFluids.UF6);
        silex.currentFill = 500;
        CompoundTag fluidTag = silex.saveWithoutMetadata();
        SilexEntity fluidLoaded = new SilexEntity(helper.absolutePos(CORE).offset(30, 0, 30), silex.getBlockState());
        fluidLoaded.load(fluidTag);
        if (fluidLoaded.current == null || !fluidLoaded.current.isFluid()
                || fluidLoaded.current.fluid() != HbmFluids.UF6 || fluidLoaded.currentFill != 500) {
            helper.fail("NBT did not restore the fluid input buffer"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static void tickWithMode(SilexEntity silex, FelWavelength mode, int ticks) {
        for (int i = 0; i < ticks; i++) {
            silex.mode = mode;
            silex.tick();
        }
    }

    public static SilexEntity buildSilex(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = SilexRegistration.MACHINE_SILEX.get().defaultBlockState().setValue(SilexBlock.FACING, facing);
        BlockPos anchor = core.relative(facing, SilexLayout.OFFSET);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((SilexBlock) state.getBlock()).setPlacedBy(helper.getLevel(), anchor, state, null, ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(core) instanceof SilexEntity silex ? silex : null;
    }
}
