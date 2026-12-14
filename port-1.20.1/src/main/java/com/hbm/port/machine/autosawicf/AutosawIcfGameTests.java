package com.hbm.port.machine.autosawicf;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the autosaw / ICF-press slice: the original ids, block values, loot, fuel
 * tables, pellet arithmetic, the exact press operation, the tree felling of the original BFS and
 * the NBT of both machines.
 *
 * <p>The template is the slice-local 25 x 12 x 25 {@code autosawicf_layout}. The saw sits at
 * (4, 2, 12) and the tree of the sweep test at (5, 3..7, 8), which is +1/-4, i.e. the exact
 * direction the arm covers at yaw 14, so the deterministic tick loop below cuts it without any
 * dependence on random world content. Tests drive the block entities directly, exactly like the
 * earlier machine slices.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AutosawIcfGameTests {
    private static final BlockPos SAW = new BlockPos(4, 2, 12);
    private static final BlockPos PRESS = new BlockPos(16, 2, 12);
    private static final BlockPos TREE_GROUND = new BlockPos(5, 2, 8);
    private static final BlockPos TREE_BASE = new BlockPos(5, 3, 8);
    private static final String TEMPLATE = "autosawicf_layout";

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        expectBlockId(helper, AutosawIcfRegistration.MACHINE_AUTOSAW.get(), "machine_autosaw");
        expectBlockId(helper, AutosawIcfRegistration.MACHINE_ICF_PRESS.get(), "machine_icf_press");
        expectItemId(helper, AutosawIcfRegistration.MACHINE_AUTOSAW_ITEM.get(), "machine_autosaw");
        expectItemId(helper, AutosawIcfRegistration.MACHINE_ICF_PRESS_ITEM.get(), "machine_icf_press");
        expectItemId(helper, AutosawIcfRegistration.ICF_PELLET.get(), "icf_pellet");
        if (AutosawIcfRegistration.machines().size() != 2) { helper.fail("The slice must register two machines"); return; }

        expectBlockValues(helper, AutosawIcfRegistration.MACHINE_AUTOSAW.get(), 5.0F, 10.0F);
        expectBlockValues(helper, AutosawIcfRegistration.MACHINE_ICF_PRESS.get(), 5.0F, 60.0F);

        if (!AutosawIcfRegistration.MACHINE_AUTOSAW.get().getDescriptionId().equals("block.hbm.machine_autosaw")
                || !AutosawIcfRegistration.MACHINE_ICF_PRESS.get().getDescriptionId().equals("block.hbm.machine_icf_press")) {
            helper.fail("A block description id differs from block.hbm.<id>"); return;
        }
        if (!AutosawIcfRegistration.MACHINE_AUTOSAW.get().getLootTable().equals(AutosawIcfRegistration.id("blocks/machine_autosaw"))
                || !AutosawIcfRegistration.MACHINE_ICF_PRESS.get().getLootTable().equals(AutosawIcfRegistration.id("blocks/machine_icf_press"))) {
            helper.fail("A machine loot table is not hbm:blocks/<id>"); return;
        }
        if (AutosawIcfRegistration.MACHINE_AUTOSAW.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The autosaw lost its loot table"); return;
        }

        ResourceLocation menu = BuiltInRegistries.MENU.getKey(AutosawIcfRegistration.ICF_PRESS_MENU.get());
        if (menu == null || !menu.equals(AutosawIcfRegistration.id("icf_press"))) { helper.fail("Menu id is " + menu); return; }
        ResourceLocation sawType = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(AutosawIcfRegistration.MACHINE_AUTOSAW_ENTITY.get());
        ResourceLocation pressType = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(AutosawIcfRegistration.MACHINE_ICF_PRESS_ENTITY.get());
        if (sawType == null || !sawType.equals(AutosawIcfRegistration.id("machine_autosaw"))
                || pressType == null || !pressType.equals(AutosawIcfRegistration.id("machine_icf_press"))) {
            helper.fail("A block entity type is registered under the wrong id: " + sawType + " / " + pressType); return;
        }

        if (!helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).containsKey(BlenderDamageType.BLENDER)) {
            helper.fail("hbm:blender damage type is missing"); return;
        }
        if (new ItemStack(AutosawIcfRegistration.ICF_PELLET.get()).getMaxStackSize() != 1) {
            helper.fail("The ICF pellet must be stack size 1"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelTableKeepsTheOriginalThirteenEntries(GameTestHelper helper) {
        List<String> names = IcfFuel.names();
        if (!names.equals(List.of("HYDROGEN", "DEUTERIUM", "TRITIUM", "HELIUM3", "HELIUM4", "LITHIUM", "BERYLLIUM",
                "BORON", "CARBON", "OXYGEN", "SODIUM", "CHLORINE", "CALCIUM"))) {
            helper.fail("The ICF fuel ordinals changed: " + names); return;
        }
        expectFuel(helper, IcfFuel.HYDROGEN, 0x4040FF, 1.00D, 0.85D, 1.00D);
        expectFuel(helper, IcfFuel.BORON, 0x697F89, 3.00D, 0.50D, 3.50D);
        expectFuel(helper, IcfFuel.CALCIUM, 0xD2C7A9, 3.00D, 1.00D, 9.75D);

        if (IcfFuel.fromFluid(HbmFluids.DEUTERIUM) != IcfFuel.DEUTERIUM
                || IcfFuel.fromFluid(HbmFluids.HELIUM4) != IcfFuel.HELIUM4
                || IcfFuel.fromFluid(HbmFluids.CHLORINE) != IcfFuel.CHLORINE
                || IcfFuel.fromFluid(HbmFluids.WOODOIL) != null
                || IcfFuel.fromFluid(HbmFluids.NONE) != null) {
            helper.fail("The fluid fuel map changed"); return;
        }
        if (IcfFuel.fromItem(new ItemStack(MissingItems2Registration.item("lithium"))) != IcfFuel.LITHIUM
                || IcfFuel.fromItem(new ItemStack(HbmPort.INGOT_BERYLLIUM.get())) != IcfFuel.BERYLLIUM
                || IcfFuel.fromItem(new ItemStack(missingItem("ingot_graphite"))) != IcfFuel.CARBON
                || IcfFuel.fromItem(new ItemStack(Items.DIRT)) != null
                || IcfFuel.fromItem(ItemStack.EMPTY) != null) {
            helper.fail("The item fuel map changed"); return;
        }
        if (IcfFuel.itemFuelIds().size() != 9) { helper.fail("The material table must list nine item ids"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pelletNbtAndDepletionKeepTheOriginalMath(GameTestHelper helper) {
        ItemStack pellet = IcfPelletItem.setup(IcfFuel.DEUTERIUM, IcfFuel.TRITIUM, false);
        if (pellet.getTag() == null || pellet.getTag().getByte("type1") != 1 || pellet.getTag().getByte("type2") != 2
                || pellet.getTag().getBoolean("muon")) {
            helper.fail("setup() did not write type1=1 type2=2 muon=false"); return;
        }
        if (IcfPelletItem.getType(pellet, true) != IcfFuel.DEUTERIUM || IcfPelletItem.getType(pellet, false) != IcfFuel.TRITIUM) {
            helper.fail("getType() disagrees with setup()"); return;
        }
        if (IcfPelletItem.getMaxDepletion(pellet) != 50_000_000_000L) {
            helper.fail("Deuterium/tritium depletion is " + IcfPelletItem.getMaxDepletion(pellet)); return;
        }
        ItemStack lithium = IcfPelletItem.setup(IcfFuel.LITHIUM, IcfFuel.OXYGEN, false);
        if (IcfPelletItem.getMaxDepletion(lithium) != (long) (50_000_000_000L / 0.85D / 1.50D)) {
            helper.fail("Lithium/oxygen depletion is " + IcfPelletItem.getMaxDepletion(lithium)); return;
        }
        ItemStack beryllium = IcfPelletItem.setup(IcfFuel.BERYLLIUM, IcfFuel.CALCIUM, false);
        if (IcfPelletItem.getFusingDifficulty(beryllium) != 243_750_000L) {
            helper.fail("Beryllium/calcium heat is " + IcfPelletItem.getFusingDifficulty(beryllium)); return;
        }
        if (IcfPelletItem.getFusingDifficulty(IcfPelletItem.setup(IcfFuel.BERYLLIUM, IcfFuel.CALCIUM, true)) != 60_937_500L) {
            helper.fail("A muon pellet must need a quarter of the heat"); return;
        }
        long released = IcfPelletItem.react(beryllium, 1_000L);
        if (released != 6_000L || IcfPelletItem.getDepletion(beryllium) != 1_000L) {
            helper.fail("react() released " + released + " and stored " + IcfPelletItem.getDepletion(beryllium)); return;
        }
        if (IcfPelletItem.getType(pellet.copy(), true) != IcfFuel.DEUTERIUM) { helper.fail("A copied pellet lost its fuel"); return; }
        ItemStack bare = new ItemStack(AutosawIcfRegistration.ICF_PELLET.get());
        if (IcfPelletItem.getType(bare, true) != IcfFuel.DEUTERIUM || IcfPelletItem.getType(bare, false) != IcfFuel.TRITIUM) {
            helper.fail("An untagged pellet must default to deuterium/tritium"); return;
        }
        if (IcfPelletItem.fuelColor(IcfPelletItem.setup(IcfFuel.HYDROGEN, IcfFuel.HYDROGEN, false)) != 0x4040FF) {
            helper.fail("The pellet tint is not the average fuel colour"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pressFillsOneExactPelletFromFluidFuels(GameTestHelper helper) {
        IcfPressEntity press = press(helper);
        press.tanks[0].setTankType(HbmFluids.DEUTERIUM);
        press.tanks[0].setFill(5_000);
        press.tanks[1].setTankType(HbmFluids.TRITIUM);
        press.tanks[1].setFill(5_000);
        press.setItem(IcfPressEntity.SLOT_PELLET_IN, new ItemStack(IcfPressEntity.emptyPelletItem()));

        press.press();

        ItemStack out = press.getItem(IcfPressEntity.SLOT_PELLET_OUT);
        if (!out.is(AutosawIcfRegistration.ICF_PELLET.get()) || out.getCount() != 1) {
            helper.fail("The press produced " + out); return;
        }
        if (IcfPelletItem.getType(out, true) != IcfFuel.DEUTERIUM || IcfPelletItem.getType(out, false) != IcfFuel.TRITIUM
                || IcfPelletItem.isMuonCatalyzed(out)) {
            helper.fail("The produced pellet carries the wrong fuel NBT"); return;
        }
        if (press.tanks[0].getFill() != 4_000 || press.tanks[1].getFill() != 4_000) {
            helper.fail("The press used " + (5_000 - press.tanks[0].getFill()) + "/" + (5_000 - press.tanks[1].getFill()) + " mB"); return;
        }
        if (!press.getItem(IcfPressEntity.SLOT_PELLET_IN).isEmpty()) { helper.fail("The empty pellet was not consumed"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pressUsesItemFuelAndSpendsOneMuon(GameTestHelper helper) {
        IcfPressEntity press = press(helper);
        press.tanks[0].setTankType(HbmFluids.DEUTERIUM);
        press.tanks[1].setTankType(HbmFluids.TRITIUM);
        press.tanks[1].setFill(1_000);
        press.muon = 1;
        press.setItem(IcfPressEntity.SLOT_PELLET_IN, new ItemStack(IcfPressEntity.emptyPelletItem()));
        press.setItem(IcfPressEntity.SLOT_FUEL_LEFT, new ItemStack(MissingItems2Registration.item("lithium")));

        press.press();

        ItemStack out = press.getItem(IcfPressEntity.SLOT_PELLET_OUT);
        if (IcfPelletItem.getType(out, true) != IcfFuel.LITHIUM || !IcfPelletItem.isMuonCatalyzed(out)) {
            helper.fail("The item fuel or the muon flag is wrong: " + out); return;
        }
        if (press.muon != 0) { helper.fail("The press kept " + press.muon + " muons"); return; }
        if (!press.getItem(IcfPressEntity.SLOT_FUEL_LEFT).isEmpty()) { helper.fail("The lithium was not consumed"); return; }
        if (press.tanks[1].getFill() != 0) { helper.fail("The tritium was not consumed"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pressRefusesEqualFuelsAnOccupiedOutputAndAMissingPellet(GameTestHelper helper) {
        IcfPressEntity press = press(helper);
        press.tanks[0].setTankType(HbmFluids.DEUTERIUM);
        press.tanks[0].setFill(1_000);
        press.tanks[1].setTankType(HbmFluids.DEUTERIUM);
        press.tanks[1].setFill(1_000);
        press.setItem(IcfPressEntity.SLOT_PELLET_IN, new ItemStack(IcfPressEntity.emptyPelletItem()));
        press.press();
        if (!press.getItem(IcfPressEntity.SLOT_PELLET_OUT).isEmpty()) { helper.fail("Two identical fuels were pressed"); return; }

        press.tanks[1].setTankType(HbmFluids.TRITIUM);
        press.tanks[1].setFill(1_000);
        press.setItem(IcfPressEntity.SLOT_PELLET_OUT, new ItemStack(Items.STICK));
        press.press();
        if (press.tanks[0].getFill() != 1_000 || press.tanks[1].getFill() != 1_000) { helper.fail("A full output slot was ignored"); return; }
        press.setItem(IcfPressEntity.SLOT_PELLET_OUT, ItemStack.EMPTY);

        press.setItem(IcfPressEntity.SLOT_PELLET_IN, ItemStack.EMPTY);
        press.press();
        if (!press.getItem(IcfPressEntity.SLOT_PELLET_OUT).isEmpty()) { helper.fail("The press ran without an empty pellet"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pressMuonCapsuleRefillsTheBuffer(GameTestHelper helper) {
        IcfPressEntity press = press(helper);
        press.setItem(IcfPressEntity.SLOT_MUON_IN, new ItemStack(IcfPressEntity.muonItem()));
        press.tick();
        if (press.muon != 16) { helper.fail("The capsule gave " + press.muon + " muons"); return; }
        if (!press.getItem(IcfPressEntity.SLOT_MUON_OUT).is(hbmItem("particle_empty"))) {
            helper.fail("The empty capsule did not land in slot 3: " + press.getItem(IcfPressEntity.SLOT_MUON_OUT)); return;
        }
        if (!press.getItem(IcfPressEntity.SLOT_MUON_IN).isEmpty()) { helper.fail("The muon capsule was not consumed"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pressNbtRoundTrip(GameTestHelper helper) {
        IcfPressEntity press = press(helper);
        press.tanks[0].setTankType(HbmFluids.HELIUM3);
        press.tanks[0].setFill(3_210);
        press.tanks[1].setTankType(HbmFluids.OXYGEN);
        press.tanks[1].setFill(4_321);
        press.muon = 7;
        press.setItem(IcfPressEntity.SLOT_FUEL_LEFT, new ItemStack(MissingItems2Registration.item("lithium")));
        press.setItem(IcfPressEntity.SLOT_PELLET_IN, new ItemStack(IcfPressEntity.emptyPelletItem()));

        CompoundTag tag = press.saveWithoutMetadata();
        IcfPressEntity loaded = new IcfPressEntity(helper.absolutePos(PRESS), press.getBlockState());
        loaded.load(tag);

        if (loaded.tanks[0].getTankType() != HbmFluids.HELIUM3 || loaded.tanks[0].getFill() != 3_210
                || loaded.tanks[1].getTankType() != HbmFluids.OXYGEN || loaded.tanks[1].getFill() != 4_321
                || loaded.muon != 7) {
            helper.fail("The press tanks or muon did not round-trip"); return;
        }
        if (!loaded.getItem(IcfPressEntity.SLOT_FUEL_LEFT).is(MissingItems2Registration.item("lithium")) || loaded.getItem(IcfPressEntity.SLOT_PELLET_IN).isEmpty()) {
            helper.fail("The press inventory did not round-trip"); return;
        }
        if (!tag.contains("t0") || tag.getInt("t0_type") != HbmFluids.HELIUM3.getId()) {
            helper.fail("The tank NBT keys changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pressMenuKeepsTheOriginalLayout(GameTestHelper helper) {
        IcfPressEntity press = press(helper);
        Player player = helper.makeMockPlayer();
        IcfPressMenu menu = new IcfPressMenu(0, player.getInventory(), press, press.data(), helper.absolutePos(PRESS));
        if (menu.slots.size() != IcfPressEntity.INVENTORY_SIZE + 36) {
            helper.fail("The menu has " + menu.slots.size() + " slots"); return;
        }
        expectSlot(helper, menu, 0, 98, 18);
        expectSlot(helper, menu, 1, 98, 54);
        expectSlot(helper, menu, 2, 8, 18);
        expectSlot(helper, menu, 3, 8, 54);
        expectSlot(helper, menu, 4, 62, 54);
        expectSlot(helper, menu, 5, 134, 54);
        expectSlot(helper, menu, 6, 62, 18);
        expectSlot(helper, menu, 7, 134, 18);
        expectSlot(helper, menu, 8, 8, 97);
        expectSlot(helper, menu, 44 - 9, 8, 155);
        if (menu.tankCapacity() != 16_000 || menu.maxMuon() != 16) { helper.fail("The menu constants changed"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void autosawBurnsOneMilliBucketPerSecondAndStopsWhenDry(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        saw.tank.setTankType(HbmFluids.WOODOIL);
        saw.tank.setFill(2);
        saw.burnFuel();
        if (saw.tank.getFill() != 1 || !saw.isOn) { helper.fail("The first burn left " + saw.tank.getFill() + " mB / on=" + saw.isOn); return; }
        saw.burnFuel();
        if (saw.tank.getFill() != 0 || !saw.isOn) { helper.fail("The second burn left " + saw.tank.getFill() + " mB / on=" + saw.isOn); return; }
        saw.burnFuel();
        if (saw.tank.getFill() != 0 || saw.isOn) { helper.fail("An empty tank still reports isOn"); return; }
        if (AutosawEntity.FUEL_INTERVAL != 20 || AutosawEntity.TANK_CAPACITY != 100) { helper.fail("The fuel constants changed"); return; }
        if (AutosawEntity.acceptedFuels.size() != 5 || !AutosawEntity.acceptedFuels.contains(HbmFluids.COALCREOSOTE)
                || !AutosawEntity.acceptedFuels.contains(HbmFluids.FISHOIL) || AutosawEntity.acceptedFuels.contains(HbmFluids.WATER)) {
            helper.fail("The accepted fuel set changed: " + AutosawEntity.acceptedFuels); return;
        }
        if (AutosawEntity.MIN_DIST != 2 || AutosawEntity.MAX_DIST != 9 || AutosawEntity.FELL_BFS_RADIUS != 19
                || AutosawEntity.FELL_MAX_BASE_DEPTH != 16 || AutosawEntity.FELL_VERTICAL_RANGE != 32) {
            helper.fail("The original distances changed"); return;
        }
        if (AutosawEntity.directions().size() != 18) { helper.fail("The felling BFS must use 18 directions"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void autosawCutsTheOriginalTreeWithExactDrops(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        plantTree(helper);

        BlockPos base = helper.absolutePos(TREE_BASE);
        saw.fellTree(base.getX(), base.getY(), base.getZ());

        // The base cell is replanted with a sapling; the four logs above it are only removed.
        for (int i = 1; i < 5; i++) {
            BlockPos log = TREE_BASE.above(i);
            if (!helper.getBlockState(log).isAir()) {
                helper.fail("The log at " + log + " survived the felling"); return;
            }
        }
        if (!helper.getBlockState(TREE_BASE).is(Blocks.OAK_SAPLING)) {
            helper.fail("The trunk base was not replanted: " + helper.getBlockState(TREE_BASE)); return;
        }
        int logs = countDrops(helper, Items.OAK_LOG);
        if (logs != 5) { helper.fail("The felling dropped " + logs + " oak logs instead of 5"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void autosawSweepFindsAndCutsTheTreeInFrontOfTheArm(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        plantTree(helper);
        saw.tank.setFill(50);
        saw.isOn = true;

        for (int tick = 0; tick < 20; tick++) saw.tick();

        // The returning arm cuts the sapling the felling replanted, exactly like the original saw.
        for (int i = 0; i < 5; i++) {
            BlockPos log = TREE_BASE.above(i);
            if (helper.getBlockState(log).is(Blocks.OAK_LOG)) {
                helper.fail("The sweep did not fell the log at " + log + ", state=" + saw.state()
                        + " yaw=" + saw.rotationYaw + " pitch=" + saw.rotationPitch); return;
            }
        }
        if (countDrops(helper, Items.OAK_LOG) != 5) {
            helper.fail("The sweep dropped " + countDrops(helper, Items.OAK_LOG) + " logs"); return;
        }
        if (saw.rotationYaw < 5) { helper.fail("The search sweep did not turn: yaw " + saw.rotationYaw); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void autosawSuspensionStopsTheSweepAndTheCut(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        plantTree(helper);
        saw.tank.setFill(50);
        saw.isOn = true;
        saw.isSuspended = true;

        for (int tick = 0; tick < 20; tick++) saw.tick();

        if (saw.rotationYaw != 0F) { helper.fail("A suspended saw turned to yaw " + saw.rotationYaw); return; }
        if (!helper.getBlockState(TREE_BASE).is(Blocks.OAK_LOG)) { helper.fail("A suspended saw cut the tree"); return; }
        if (saw.tank.getFill() != 50) { helper.fail("A suspended saw burned fuel"); return; }

        saw.isSuspended = false;
        saw.burnFuel();
        if (!saw.isOn) { helper.fail("The saw did not resume after the suspension was cleared"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void autosawNbtRoundTrip(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        saw.tank.setTankType(HbmFluids.ETHANOL);
        saw.tank.setFill(42);
        saw.isOn = true;
        saw.isSuspended = true;
        saw.rotationYaw = 123.5F;
        saw.rotationPitch = 45F;

        CompoundTag tag = saw.saveWithoutMetadata();
        if (!tag.contains("t_type") || tag.getInt("t") != 42 || !tag.getBoolean("isSuspended")) {
            helper.fail("The autosaw NBT keys changed"); return;
        }
        AutosawEntity loaded = new AutosawEntity(helper.absolutePos(SAW), saw.getBlockState());
        loaded.load(tag);
        if (loaded.tank.getTankType() != HbmFluids.ETHANOL || loaded.tank.getFill() != 42
                || !loaded.isOn || !loaded.isSuspended || loaded.rotationYaw != 123.5F || loaded.rotationPitch != 45F) {
            helper.fail("The autosaw state did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void autosawIdentifierAndScrewdriverKeepTheOriginalActions(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        BlockState state = helper.getBlockState(SAW);
        Player player = holder(helper);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.ETHANOL, HbmFluids.NONE));
        InteractionResult accepted = state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(SAW)), Direction.UP, helper.absolutePos(SAW), false));
        if (!accepted.consumesAction() || saw.tank.getTankType() != HbmFluids.ETHANOL) {
            helper.fail("The identifier did not retype the accepted fuel: " + saw.tank.getTankType()); return;
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(SAW)), Direction.UP, helper.absolutePos(SAW), false));
        if (saw.tank.getTankType() != HbmFluids.ETHANOL) { helper.fail("A non-fuel fluid was accepted"); return; }

        AutosawBlock block = (AutosawBlock) state.getBlock();
        if (!block.onToolUse(helper.getLevel(), player, helper.absolutePos(SAW), Direction.UP, 0.5F, 0.5F, 0.5F, SpecialToolType.SCREWDRIVER)) {
            helper.fail("The screwdriver action was refused"); return;
        }
        if (!saw.isSuspended) { helper.fail("The screwdriver did not suspend the saw"); return; }
        block.onToolUse(helper.getLevel(), player, helper.absolutePos(SAW), Direction.UP, 0.5F, 0.5F, 0.5F, SpecialToolType.SCREWDRIVER);
        if (saw.isSuspended) { helper.fail("The screwdriver did not resume the saw"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void autosawFluidReceiverTakesOnlyTheTankType(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        saw.tank.setTankType(HbmFluids.WOODOIL);
        long left = saw.transferFluid(HbmFluids.WOODOIL, 0, 40);
        if (left != 0 || saw.tank.getFill() != 40) { helper.fail("The saw refused wood oil: " + left + " left, " + saw.tank.getFill() + " mB"); return; }
        long water = saw.transferFluid(HbmFluids.WATER, 0, 10);
        if (water != 10 || saw.tank.getFill() != 40) { helper.fail("The saw accepted water"); return; }
        if (saw.getDemand(HbmFluids.WOODOIL, 0) != 60 || saw.getDemand(HbmFluids.WATER, 0) != 0) {
            helper.fail("The receiver demand is wrong"); return;
        }
        if (saw.canConnect(HbmFluids.WATER, Direction.NORTH) || !saw.canConnect(HbmFluids.WOODOIL, Direction.NORTH)) {
            helper.fail("canConnect does not follow the tank type"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void neitherMachineUsesEnergySoTheGateIsFuelAndInputs(GameTestHelper helper) {
        AutosawEntity saw = saw(helper);
        IcfPressEntity press = press(helper);
        if (saw instanceof IEnergyReceiver || press instanceof IEnergyReceiver) {
            helper.fail("A 1.7.10 autosaw or ICF press has no energy buffer"); return;
        }
        if (saw.tank.getFill() != 0 || saw.isOn) { helper.fail("A new saw must start empty and off"); return; }
        saw.burnFuel();
        if (saw.isOn) { helper.fail("The saw started without fuel"); return; }
        press.setItem(IcfPressEntity.SLOT_PELLET_IN, new ItemStack(IcfPressEntity.emptyPelletItem()));
        press.press();
        if (!press.getItem(IcfPressEntity.SLOT_PELLET_OUT).isEmpty()) { helper.fail("The press ran without both fuels"); return; }
        helper.succeed();
    }

    /// HELPERS ///

    private static AutosawEntity saw(GameTestHelper helper) {
        helper.setBlock(SAW, AutosawIcfRegistration.MACHINE_AUTOSAW.get());
        AutosawEntity saw = helper.getBlockEntity(SAW) instanceof AutosawEntity entity ? entity : null;
        if (saw == null) throw new IllegalStateException("Missing autosaw block entity at " + SAW);
        return saw;
    }

    private static IcfPressEntity press(GameTestHelper helper) {
        helper.setBlock(PRESS, AutosawIcfRegistration.MACHINE_ICF_PRESS.get());
        IcfPressEntity press = helper.getBlockEntity(PRESS) instanceof IcfPressEntity entity ? entity : null;
        if (press == null) throw new IllegalStateException("Missing ICF press block entity at " + PRESS);
        return press;
    }

    private static Player holder(GameTestHelper helper) { return helper.makeMockPlayer(); }

    /** Grass under the trunk, five oak logs and a leaf cap, all inside the felling radius. */
    private static void plantTree(GameTestHelper helper) {
        helper.setBlock(TREE_GROUND, Blocks.GRASS_BLOCK);
        for (int i = 0; i < 5; i++) helper.setBlock(TREE_BASE.above(i), Blocks.OAK_LOG);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 2; dy <= 3; dy++) {
                    BlockPos leaves = TREE_BASE.offset(dx, dy, dz);
                    if (helper.getBlockState(leaves).isAir()) helper.setBlock(leaves, Blocks.OAK_LEAVES);
                }
            }
        }
    }

    private static int countDrops(GameTestHelper helper, Item item) {
        BlockPos centre = helper.absolutePos(new BlockPos(12, 6, 12));
        int count = 0;
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(14))) {
            if (entity.getItem().is(item)) count += entity.getItem().getCount();
        }
        return count;
    }

    private static Item missingItem(String id) { return MissingItemsRegistration.item(id); }

    private static Item hbmItem(String id) { return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)); }

    private static void expectSlot(GameTestHelper helper, IcfPressMenu menu, int index, int x, int y) {
        if (menu.slots.get(index).x != x || menu.slots.get(index).y != y) {
            helper.fail("Slot " + index + " is at (" + menu.slots.get(index).x + "," + menu.slots.get(index).y + ")");
        }
    }

    private static void expectFuel(GameTestHelper helper, IcfFuel fuel, int color, double reaction, double depletion, double fusing) {
        if (fuel.color != color || fuel.reactionMult != reaction || fuel.depletionSpeed != depletion || fuel.fusingDifficulty != fusing) {
            helper.fail("IcfFuel." + fuel.name() + " lost its original values");
        }
    }

    private static void expectBlockId(GameTestHelper helper, Block block, String id) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null || !key.equals(AutosawIcfRegistration.id(id))) helper.fail("Block " + id + " is registered as " + key);
    }

    private static void expectItemId(GameTestHelper helper, Item item, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !key.equals(AutosawIcfRegistration.id(id))) helper.fail("Item " + id + " is registered as " + key);
    }

    private static void expectBlockValues(GameTestHelper helper, Block block, float hardness, float resistance) {
        if (block.defaultDestroyTime() != hardness || block.getExplosionResistance() != resistance) {
            helper.fail(block + " does not keep the original hardness/resistance " + hardness + "/" + resistance);
        }
        if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail(block + " is not in the slice pickaxe tag");
        }
    }
}
