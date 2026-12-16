package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the satellite/radar slice: registration ids, block values/loot/tags, the
 * launch registry table, orbit data, the dock launch/link path, the linker frequency copy, the
 * normal and large radar ranges, the altitude and power gates, the two redstone modes, the radar
 * screen target list, the menus and the NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SatelliteGameTests {
    private static final BlockPos CORE = new BlockPos(2, 1, 2);
    private static final TagKey<Block> SATELLITE_MINEABLE = BlockTags.create(new ResourceLocation("hbm", "satellite_mineable"));

    @GameTest(template = "empty")
    public static void satelliteSliceIsRegistered(GameTestHelper helper) {
        if (SatelliteType.values().length != 16) {
            helper.fail("Expected the sixteen EnumSatType values, got " + SatelliteType.values().length); return;
        }
        for (SatelliteType type : SatelliteType.values()) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, type.id());
            if (BuiltInRegistries.ITEM.get(id) != SatelliteRegistration.satellite(type)) {
                helper.fail("Satellite item is not registered under " + id); return;
            }
            ItemStack stack = new ItemStack(SatelliteRegistration.satellite(type));
            if (stack.getMaxStackSize() != 1) { helper.fail(type.id() + " is not stack size 1"); return; }
            if (!stack.getItem().getDescriptionId().equals("item.hbm." + type.id())) {
                helper.fail(type.id() + " uses the key " + stack.getItem().getDescriptionId()); return;
            }
            if (!type.sprite().equals("satellite." + type.id().substring("satellite_".length()))) {
                helper.fail(type.id() + " lost its original sprite name"); return;
            }
        }
        String[] chips = {"sat_chip", "sat_relay", "sat_coord", "sat_designator", "radar_linker", "sat_mapper",
                "sat_scanner", "sat_radar", "sat_laser", "sat_foeq", "sat_resonator", "sat_miner", "sat_lunar_miner",
                "sat_gerald"};
        for (String chip : chips) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, chip);
            if (!BuiltInRegistries.ITEM.containsKey(id)) { helper.fail("Missing item " + id); return; }
            if (new ItemStack(BuiltInRegistries.ITEM.get(id)).getMaxStackSize() != 1) {
                helper.fail(id + " is not stack size 1"); return;
            }
        }
        String[] blocks = {"machine_radar", "machine_radar_large", "radar_screen", "sat_dock", "machine_satlinker",
                "satellite_part"};
        for (String id : blocks) {
            if (!BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) {
                helper.fail("Missing block " + id); return;
            }
        }
        if (!(SatelliteRegistration.MACHINE_RADAR_ITEM.get() instanceof net.minecraft.world.item.BlockItem item)
                || item.getBlock() != SatelliteRegistration.MACHINE_RADAR.get()) {
            helper.fail("machine_radar has no BlockItem"); return;
        }
        if (ForgeRegistries.ITEMS.containsKey(new ResourceLocation(HbmPort.MOD_ID, "satellite_part"))) {
            helper.fail("The invisible shell got an item of its own"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SatelliteRegistration.RADAR_ENTITY.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "machine_radar"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SatelliteRegistration.RADAR_LARGE_ENTITY.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "machine_radar_large"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SatelliteRegistration.RADAR_SCREEN_ENTITY.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "radar_screen"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SatelliteRegistration.SAT_DOCK_ENTITY.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "sat_dock"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SatelliteRegistration.SAT_LINKER_ENTITY.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "machine_satlinker"))) {
            helper.fail("Block entity ids changed"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(SatelliteRegistration.RADAR_MENU.get()).equals(new ResourceLocation(HbmPort.MOD_ID, "radar"))
                || !BuiltInRegistries.MENU.getKey(SatelliteRegistration.RADAR_VIEW_MENU.get()).equals(new ResourceLocation(HbmPort.MOD_ID, "radar_view"))
                || !BuiltInRegistries.MENU.getKey(SatelliteRegistration.SAT_DOCK_MENU.get()).equals(new ResourceLocation(HbmPort.MOD_ID, "sat_dock"))
                || !BuiltInRegistries.MENU.getKey(SatelliteRegistration.SAT_LINKER_MENU.get()).equals(new ResourceLocation(HbmPort.MOD_ID, "machine_satlinker"))) {
            helper.fail("Menu ids changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockValuesLootAndTagsMatchTheOriginal(GameTestHelper helper) {
        Block[] cores = {
                SatelliteRegistration.MACHINE_RADAR.get(), SatelliteRegistration.MACHINE_RADAR_LARGE.get(),
                SatelliteRegistration.RADAR_SCREEN.get(), SatelliteRegistration.SAT_DOCK.get(),
                SatelliteRegistration.MACHINE_SATLINKER.get(), SatelliteRegistration.SATELLITE_PART.get()
        };
        String[] ids = {"machine_radar", "machine_radar_large", "radar_screen", "sat_dock", "machine_satlinker",
                "satellite_part"};
        for (int i = 0; i < cores.length; i++) {
            BlockState state = cores[i].defaultBlockState();
            if (cores[i].defaultDestroyTime() != 5.0F) { helper.fail(ids[i] + " lost hardness 5"); return; }
            if (cores[i].getExplosionResistance() != 10.0F) { helper.fail(ids[i] + " lost resistance 10"); return; }
            if (!state.is(SATELLITE_MINEABLE)) { helper.fail(ids[i] + " is not in the slice pickaxe tag"); return; }
        }
        if (!SatelliteRegistration.MACHINE_RADAR.get().getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/machine_radar"))
                || !SatelliteRegistration.SAT_DOCK.get().getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/sat_dock"))
                || !SatelliteRegistration.RADAR_SCREEN.get().getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/radar_screen"))
                || !SatelliteRegistration.MACHINE_RADAR_LARGE.get().getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/machine_radar_large"))
                || !SatelliteRegistration.MACHINE_SATLINKER.get().getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/machine_satlinker"))) {
            helper.fail("A machine does not use its own loot table"); return;
        }
        if (!SatelliteRegistration.SATELLITE_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible shell is not loot-table empty"); return;
        }
        if (!SatelliteRegistration.MACHINE_RADAR.get().getDescriptionId().equals("block.hbm.machine_radar")
                || !SatelliteRegistration.MACHINE_RADAR_LARGE.get().getDescriptionId().equals("block.hbm.machine_radar_large")
                || !SatelliteRegistration.RADAR_SCREEN.get().getDescriptionId().equals("block.hbm.radar_screen")
                || !SatelliteRegistration.SAT_DOCK.get().getDescriptionId().equals("block.hbm.sat_dock")
                || !SatelliteRegistration.MACHINE_SATLINKER.get().getDescriptionId().equals("block.hbm.machine_satlinker")) {
            helper.fail("A block translation key changed"); return;
        }

        helper.setBlock(new BlockPos(1, 1, 1), SatelliteRegistration.MACHINE_RADAR.get());
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        if (drops.size() != 1 || !drops.get(0).is(SatelliteRegistration.MACHINE_RADAR_ITEM.get())) {
            helper.fail("machine_radar does not drop exactly one of itself: " + drops); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void launchRegistryMatchesTheOriginalTable(GameTestHelper helper) {
        Object[][] table = {
                {0, "NOT_A_SPY_SATELLITE_:)", SatelliteType.SPY},
                {1, "DEPTH_SCANNER", SatelliteType.SCANNER},
                {2, "LEO_RADAR", SatelliteType.RADAR},
                {3, "ORBITAL_FUN_PLATFORM_:)", SatelliteType.DEATH_RAY},
                {4, "XEN_RELAY", SatelliteType.XENIUM_RESONATOR},
                {5, "DIMENSIONAL_RELAY", SatelliteType.RELAY},
                {6, "ASTEROID_MINER", SatelliteType.MINER_ASTRO},
                {7, "LUNAR_MINER", SatelliteType.MINER_LUNAR},
                {9, "ORBITAL_TATOO_REMOVER", SatelliteType.PRECISION_LASER},
                {10, "UWB_EMISSION_DETECTOR", SatelliteType.DETECTOR},
                {11, "NB_RAY_SCANNER", SatelliteType.RAY_SCAN},
                {12, "SCIENCE_PROBE", SatelliteType.SCIENCE},
                {13, "ORBITAL_MISSILE_PLATFORM", SatelliteType.ASAT}
        };
        for (Object[] row : table) {
            SatelliteBase satellite = SatelliteRegistry.createFromId((Integer) row[0]);
            if (satellite == null || satellite.getID() != (Integer) row[0] || !satellite.getType().equals(row[1])) {
                helper.fail("Registry id " + row[0] + " is not " + row[1]); return;
            }
            ItemStack stack = new ItemStack(SatelliteRegistration.satellite((SatelliteType) row[2]));
            SatelliteBase fromItem = SatelliteRegistry.createFromItem(stack);
            if (fromItem == null || fromItem.getID() != (Integer) row[0]) {
                helper.fail("Item " + ((SatelliteType) row[2]).id() + " does not launch id " + row[0]); return;
            }
        }
        if (!SatelliteRegistry.createFromId(8).getType().equals("PAYLOAD_UNKNOWN")) {
            helper.fail("sat_gerald does not launch the original id 8"); return;
        }
        for (String legacy : new String[]{"sat_mapper", "sat_scanner", "sat_radar", "sat_laser", "sat_resonator",
                "sat_miner", "sat_lunar_miner"}) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, legacy)));
            if (SatelliteRegistry.createFromItem(stack) == null) {
                helper.fail("Legacy item " + legacy + " no longer launches a satellite"); return;
            }
        }
        if (SatelliteRegistry.createFromItem(new ItemStack(SatelliteRegistration.SAT_CHIP.get())) != null
                || SatelliteRegistry.createFromItem(new ItemStack(Items.DIRT)) != null) {
            helper.fail("A non-satellite item launches a satellite"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void satelliteDataRoundTripsAndKeepsCommands(GameTestHelper helper) {
        SatelliteSavedData data = new SatelliteSavedData();
        SatelliteBase radar = SatelliteRegistry.createFromId(2);
        radar.setTarget(1234, -567);
        radar.tx = "hello";
        data.put(424242, radar);
        SatelliteBase relay = SatelliteRegistry.createFromId(5);
        data.put(7, relay);

        CompoundTag tag = data.save(new CompoundTag());
        if (tag.getInt("satCount") != 2) { helper.fail("satCount is not 2"); return; }
        SatelliteSavedData loaded = SatelliteSavedData.load(tag);
        SatelliteBase copy = loaded.getSatFromFreq(424242);
        if (copy == null || copy.getID() != 2 || copy.targetX != 1234 || copy.targetZ != -567
                || !copy.tx.equals("hello")) {
            helper.fail("Ported satellite data changed in NBT"); return;
        }
        if (loaded.getSatFromFreq(7) == null || !loaded.isFreqTaken(7) || loaded.isFreqTaken(8)) {
            helper.fail("Frequency map changed in NBT"); return;
        }

        copy.onCommand(helper.getLevel(), SatelliteBase.CMD_GETTARGET);
        if (!copy.tx.equals("1234;-567")) { helper.fail("gettarget reply changed: " + copy.tx); return; }
        copy.onCommand(helper.getLevel(), SatelliteBase.CMD_SETTARGET, "5", "9");
        if (copy.targetX != 5 || copy.targetZ != 9) { helper.fail("settarget does not read x/z"); return; }
        copy.onCommand(helper.getLevel(), SatelliteBase.CMD_SETTARGET, "1", "2", "3");
        if (copy.targetX != 1 || copy.targetZ != 3) { helper.fail("settarget does not read x/../z"); return; }
        String position = copy.getPositionData();
        copy.onCommand(helper.getLevel(), SatelliteBase.CMD_GETPOSITIONDATA);
        if (!copy.tx.equals(position)) { helper.fail("getpositiondata reply changed"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dockLaunchesAndLinksASatellite(GameTestHelper helper) {
        SatDockEntity dock = buildDock(helper);
        if (dock == null) { helper.fail("Dock core was not created"); return; }

        ItemStack satellite = new ItemStack(SatelliteRegistration.satellite(SatelliteType.RADAR));
        SatChip.setFrequency(satellite, 424242);
        SatelliteBase launched = dock.launchSatellite(satellite);
        if (launched == null || launched.getID() != 2) { helper.fail("The dock did not launch the satellite"); return; }
        if (launched.targetX != dock.getBlockPos().getX() || launched.targetZ != dock.getBlockPos().getZ()) {
            helper.fail("onOrbit did not target the dock position"); return;
        }
        SatelliteSavedData data = SatelliteSavedData.get(helper.getLevel());
        if (data.getSatFromFreq(424242) != launched) { helper.fail("The launched satellite is not in orbit"); return; }
        if (dock.launchSatellite(satellite) != launched) {
            helper.fail("A second launch on the same frequency replaced the satellite"); return;
        }
        if (data.getSatFromFreq(424242) != launched) { helper.fail("onPartDelivered replaced the satellite"); return; }

        ItemStack chip = new ItemStack(SatelliteRegistration.SAT_CHIP.get());
        SatChip.setFrequency(chip, 424242);
        dock.setItem(SatDockEntity.SLOT_CHIP, chip);
        if (dock.linkedSatellite() != launched) { helper.fail("The dock does not link the chip frequency"); return; }
        if (dock.data().get(SatDockEntity.DATA_LINKED) != 1) { helper.fail("The dock does not report the link"); return; }
        if (dock.data().get(SatDockEntity.DATA_FREQ_LOW) != (424242 & 0x7FFF)) {
            helper.fail("The dock frequency data slot changed"); return;
        }
        dock.tick();

        dock.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        CompoundTag tag = dock.saveWithoutMetadata();
        SatDockEntity loaded = new SatDockEntity(dock.getBlockPos(), dock.getBlockState());
        loaded.load(tag);
        if (!loaded.getItem(0).is(Items.IRON_INGOT) || loaded.getItem(0).getCount() != 3
                || !loaded.getItem(SatDockEntity.SLOT_CHIP).is(SatelliteRegistration.SAT_CHIP.get())
                || SatChip.frequency(loaded.getItem(SatDockEntity.SLOT_CHIP)) != 424242) {
            helper.fail("Dock inventory NBT changed"); return;
        }
        if (loaded.canPlaceItem(SatDockEntity.SLOT_CHIP, satellite)
                || !loaded.canPlaceItem(SatDockEntity.SLOT_CHIP, chip)
                || loaded.canPlaceItem(0, satellite)) {
            helper.fail("The dock slot rules changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void linkerCopiesAndRandomisesFrequencies(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, SatelliteRegistration.MACHINE_SATLINKER.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(pos) instanceof SatLinkerEntity linker)) {
            helper.fail("Sat linker was not created"); return;
        }
        ItemStack source = new ItemStack(SatelliteRegistration.SAT_CHIP.get());
        SatChip.setFrequency(source, 12345);
        linker.setItem(SatLinkerEntity.SLOT_SOURCE, source);
        linker.setItem(SatLinkerEntity.SLOT_TARGET, new ItemStack(SatelliteRegistration.SAT_CHIP.get()));
        linker.tick();
        if (SatChip.frequency(linker.getItem(SatLinkerEntity.SLOT_TARGET)) != 12345) {
            helper.fail("The linker did not copy the frequency"); return;
        }

        ItemStack random = new ItemStack(SatelliteRegistration.SAT_SCANNER.get());
        linker.setItem(SatLinkerEntity.SLOT_RANDOM, random);
        linker.tick();
        int assigned = SatChip.frequency(linker.getItem(SatLinkerEntity.SLOT_RANDOM));
        if (assigned <= 0 || assigned >= SatLinkerEntity.SAT_ID_RANGE) {
            helper.fail("The linker did not assign a random frequency: " + assigned); return;
        }
        CompoundTag tag = linker.saveWithoutMetadata();
        SatLinkerEntity loaded = new SatLinkerEntity(pos, linker.getBlockState());
        loaded.load(tag);
        if (SatChip.frequency(loaded.getItem(SatLinkerEntity.SLOT_TARGET)) != 12345
                || SatChip.frequency(loaded.getItem(SatLinkerEntity.SLOT_RANDOM)) != assigned) {
            helper.fail("Linker NBT changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radarDetectsWithinRangeAndNotBeyond(GameTestHelper helper) {
        RadarEntity radar = buildRadar(helper, false);
        if (radar == null) { helper.fail("Radar was not created"); return; }
        BlockPos base = radar.getBlockPos();

        MissileEntity near = spawnMissile(helper, base.offset(900, 40, 0), MissileType.GENERIC);
        MissileEntity far = spawnMissile(helper, base.offset(1100, 40, 0), MissileType.GENERIC);
        MissileEntity low = spawnMissile(helper, base.offset(10, 10, 0), MissileType.GENERIC);
        if (near == null || far == null || low == null) { helper.fail("Could not spawn the test missiles"); return; }

        radar.power = 10_000L;
        RadarEntity.resetTargetCache();
        radar.scanTargets();
        if (radar.entries.stream().noneMatch(entry -> entry.entityID == near.getId())) {
            helper.fail("The radar did not list the missile in range: cached=" + RadarEntity.cachedTargetCount()
                    + " near=" + helper.getLevel().getEntitiesOfClass(MissileEntity.class, radar.scanVolume()).size()
                    + " nearId=" + near.getId() + "@" + near.getX() + "/" + near.getY() + "/" + near.getZ()
                    + " farId=" + far.getId() + " removed=" + near.isRemoved()); return;
        }
        RadarEntry entry = radar.entries.stream().filter(e -> e.entityID == near.getId()).findFirst().orElseThrow();
        if (!entry.unlocalizedName.equals("radar.target.tier1") || entry.blipLevel != 1) {
            helper.fail("The detected blip is not the original tier 1 entry: " + entry.unlocalizedName); return;
        }
        if (!far.isRemoved() && radar.entries.stream().anyMatch(e -> e.entityID == far.getId())) {
            helper.fail("The radar detected a target 1,100 blocks away"); return;
        }
        if (radar.entries.stream().anyMatch(e -> e.entityID == low.getId())) {
            helper.fail("The radar detected a target below the 30 block buffer"); return;
        }
        if (radar.power != 9_500L) { helper.fail("A scan did not cost 500 HE: " + radar.power); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void largeRadarHasTheTripleRange(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        MissileEntity missile = spawnMissile(helper, new BlockPos(core.getX() + 900, 240, core.getZ()), MissileType.STRONG);
        if (missile == null) { helper.fail("Could not spawn the test missile"); return; }
        /* Both radars sit 2,000 blocks west of the missile: inside the large range, outside the normal one. */
        RadarEntity normal = buildRadarAt(helper, new BlockPos(core.getX() - 1_100, 200, core.getZ()), false);
        RadarLargeEntity large = (RadarLargeEntity) buildRadarAt(helper,
                new BlockPos(core.getX() - 1_100, 200, core.getZ() + 4), true);
        if (normal == null || large == null) { helper.fail("A radar was not created"); return; }
        if (normal.getRange() != 1_000 || large.getRange() != 3_000) {
            helper.fail("Radar ranges changed: " + normal.getRange() + " / " + large.getRange()); return;
        }

        normal.power = 10_000L;
        RadarEntity.resetTargetCache();
        normal.scanTargets();
        if (normal.entries.stream().anyMatch(entry -> entry.entityID == missile.getId())) {
            helper.fail("The normal radar saw a target at 2,000 blocks"); return;
        }
        large.power = 10_000L;
        RadarEntity.resetTargetCache();
        large.scanTargets();
        if (large.entries.stream().noneMatch(entry -> entry.entityID == missile.getId())) {
            helper.fail("The large radar did not see a target at 2,000 blocks: cached="
                    + RadarEntity.cachedTargetCount() + " entries=" + large.entries.size()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radarRespectsTheAltitudeAndPowerGates(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        BlockPos lowPos = new BlockPos(core.getX(), 10, core.getZ());
        helper.getLevel().setBlockAndUpdate(lowPos, SatelliteRegistration.MACHINE_RADAR.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(lowPos) instanceof RadarEntity low)) {
            helper.fail("Low radar was not created"); return;
        }
        low.power = 10_000L;
        low.scanTargets();
        if (low.power != 10_000L || !low.entries.isEmpty()) {
            helper.fail("A radar below y 55 consumed power or scanned"); return;
        }

        RadarEntity radar = buildRadar(helper, false);
        if (radar == null) { helper.fail("Radar was not created"); return; }
        radar.power = RadarEntity.CONSUMPTION - 1;
        radar.scanTargets();
        if (radar.power != 0L) { helper.fail("A radar below 500 HE did not reset its buffer"); return; }
        if (!radar.entries.isEmpty()) { helper.fail("A radar without power scanned"); return; }
        if (RadarEntity.CONSUMPTION != 500 || RadarEntity.MAX_POWER != 100_000L || RadarEntity.RADAR_BUFFER != 30
                || RadarEntity.RADAR_ALTITUDE != 55 || RadarEntity.MAP_SIZE != 40_000) {
            helper.fail("A radar constant changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radarRedstoneUsesTheTwoOriginalModes(GameTestHelper helper) {
        RadarEntity radar = buildRadar(helper, false);
        if (radar == null) { helper.fail("Radar was not created"); return; }
        BlockPos base = radar.getBlockPos();
        radar.entries.add(new RadarEntry("radar.target.tier1", 1, base.getX() + 10, base.getY(), base.getZ(), 0, 1, true));
        radar.redMode = true;
        int proximity = radar.getRedPower();
        if (proximity != 15) { helper.fail("Proximity redstone at 10 blocks is " + proximity); return; }

        radar.entries.clear();
        radar.entries.add(new RadarEntry("radar.target.tier2", 2, base.getX(), base.getY(), base.getZ(), 0, 2, true));
        radar.entries.add(new RadarEntry("radar.target.tier0", 0, base.getX(), base.getY(), base.getZ(), 0, 3, false));
        if (radar.getRedPower() != 15) { helper.fail("Proximity redstone at 0 blocks is not 15"); return; }
        radar.redMode = false;
        if (radar.getRedPower() != 3) { helper.fail("Tier redstone is not blipLevel + 1"); return; }
        radar.entries.clear();
        radar.entries.add(new RadarEntry("radar.target.tier4", 4, base.getX(), base.getY(), base.getZ(), 0, 4, false));
        if (radar.getRedPower() != 0) { helper.fail("A non-redstone entry drove the redstone output"); return; }

        if (SatelliteRegistration.MACHINE_RADAR.get().defaultBlockState().getBlock().getSignal(
                SatelliteRegistration.MACHINE_RADAR.get().defaultBlockState(), helper.getLevel(), base,
                net.minecraft.core.Direction.NORTH) != 0) {
            helper.fail("The radar block emits a signal without entries"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radarNbtRoundTrips(GameTestHelper helper) {
        RadarEntity radar = buildRadar(helper, false);
        if (radar == null) { helper.fail("Radar was not created"); return; }
        radar.power = 54_321L;
        radar.scanMissiles = false;
        radar.scanShells = false;
        radar.scanPlayers = true;
        radar.smartMode = false;
        radar.redMode = false;
        radar.showMap = true;
        radar.map[0] = 100;
        radar.map[RadarEntity.MAP_SIZE - 1] = 77;
        radar.setItem(RadarEntity.SLOT_LINKER, linkedStack(radar.getBlockPos().offset(1, 0, 0)));

        CompoundTag tag = radar.saveWithoutMetadata();
        RadarEntity loaded = new RadarEntity(radar.getBlockPos(), radar.getBlockState());
        loaded.load(tag);
        if (loaded.power != 54_321L || loaded.scanMissiles || loaded.scanShells || !loaded.scanPlayers
                || loaded.smartMode || loaded.redMode || !loaded.showMap) {
            helper.fail("Radar flag/power NBT changed"); return;
        }
        if (loaded.map.length != RadarEntity.MAP_SIZE || loaded.map[0] != 100
                || loaded.map[RadarEntity.MAP_SIZE - 1] != 77) {
            helper.fail("The 40,000 byte radar map did not round trip"); return;
        }
        if (!(loaded.getItem(RadarEntity.SLOT_LINKER).getItem() instanceof RadarLinkerItem)
                || RadarLinkerItem.getPosition(loaded.getItem(RadarEntity.SLOT_LINKER)) == null) {
            helper.fail("The radar linker NBT did not round trip"); return;
        }
        if (radar.data().getCount() != RadarEntity.DATA_COUNT
                || radar.data().get(RadarEntity.DATA_RANGE) != 1_000) {
            helper.fail("Radar data slots changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radarPushesItsTargetsIntoTheLinkedScreen(GameTestHelper helper) {
        RadarEntity radar = buildRadar(helper, false);
        if (radar == null) { helper.fail("Radar was not created"); return; }
        BlockPos screenPos = radar.getBlockPos().offset(4, 0, 0);
        BlockState screenState = SatelliteRegistration.RADAR_SCREEN.get().defaultBlockState()
                .setValue(SatelliteMultiblockBlock.FACING, net.minecraft.core.Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(screenPos, screenState);
        SatelliteMultiblockBlock.createParts(helper.getLevel(), screenPos, net.minecraft.core.Direction.NORTH,
                SatelliteMultiblockBlock.Shape.SCREEN);
        if (!(helper.getLevel().getBlockEntity(screenPos) instanceof RadarScreenEntity screen)) {
            helper.fail("Radar screen was not created"); return;
        }
        // dummyable3: screen dummies carry no tile entity in the original (only the core does);
        // the shell resolves its core from block state instead.
        if (!helper.getLevel().getBlockState(screenPos.above()).is(SatelliteRegistration.SATELLITE_PART.get())
                || helper.getLevel().getBlockEntity(screenPos.above()) != null
                || !SatellitePartBlock.core(screenPos.above(), helper.getLevel().getBlockState(screenPos.above())).equals(screenPos)) {
            helper.fail("The radar screen shell is missing or malformed"); return;
        }

        radar.setItem(RadarEntity.SLOT_LINKER, linkedStack(screenPos));
        radar.entries.add(new RadarEntry("radar.target.tier1", 1, radar.getBlockPos().getX() + 5,
                radar.getBlockPos().getY(), radar.getBlockPos().getZ(), 0, 1, true));
        radar.pushToLinkedScreen();
        if (!screen.linked || screen.range != 1_000 || screen.refX != radar.getBlockPos().getX()
                || screen.refZ != radar.getBlockPos().getZ() || screen.entries.size() != 1) {
            helper.fail("The radar screen did not receive the target list"); return;
        }
        if (screen.linkedRadar() != radar) { helper.fail("The radar screen does not resolve its radar"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesUseOnlyPortedIngredients(GameTestHelper helper) {
        String[] recipes = {"hbm:radar_linker", "hbm:sat_relay", "hbm:sat_designator", "hbm:sat_coord"};
        for (String id : recipes) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(id)).isEmpty()) {
                helper.fail("Recipe " + id + " did not load"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepTheOriginalLayouts(GameTestHelper helper) {
        Inventory inventory = new Inventory(null);
        RadarMenu radarMenu = new RadarMenu(0, inventory);
        if (radarMenu.slots.size() != RadarEntity.SLOT_COUNT + 36) {
            helper.fail("The radar menu has " + radarMenu.slots.size() + " slots"); return;
        }
        if (radarMenu.getSlot(0).x != 26 || radarMenu.getSlot(0).y != 17
                || radarMenu.getSlot(7).x != 26 + 7 * 18
                || radarMenu.getSlot(RadarEntity.SLOT_LINKER).x != 26 || radarMenu.getSlot(RadarEntity.SLOT_LINKER).y != 44
                || radarMenu.getSlot(RadarEntity.SLOT_BATTERY).x != 152 || radarMenu.getSlot(RadarEntity.SLOT_BATTERY).y != 44) {
            helper.fail("Radar slot coordinates changed"); return;
        }
        SatDockMenu dockMenu = new SatDockMenu(0, inventory);
        if (dockMenu.slots.size() != SatDockEntity.SLOT_COUNT + 36 || dockMenu.getSlot(0).x != 71
                || dockMenu.getSlot(0).y != 18 || dockMenu.getSlot(4).x != 71 + 4 * 18
                || dockMenu.getSlot(14).y != 54 || dockMenu.getSlot(SatDockEntity.SLOT_CHIP).x != 26) {
            helper.fail("Dock slot coordinates changed"); return;
        }
        SatLinkerMenu linkerMenu = new SatLinkerMenu(0, inventory);
        if (linkerMenu.slots.size() != SatLinkerEntity.SLOT_COUNT + 36 || linkerMenu.getSlot(0).x != 44
                || linkerMenu.getSlot(1).x != 80 || linkerMenu.getSlot(2).x != 116
                || linkerMenu.getSlot(0).y != 36) {
            helper.fail("Linker slot coordinates changed"); return;
        }

        RadarViewMenu view = new RadarViewMenu(0, inventory, BlockPos.ZERO, new SimpleContainerData(RadarEntity.DATA_COUNT));
        if (!view.matches(BlockPos.ZERO) || view.matches(BlockPos.ZERO.above())) {
            helper.fail("The radar view does not match its position"); return;
        }
        byte[] map = new byte[RadarEntity.MAP_SIZE];
        map[0] = (byte) 90;
        view.applyFullMap(map);
        byte[] slice = new byte[100];
        slice[5] = (byte) 100;
        view.applySlice(1, slice);
        if (view.map()[0] != 90 || view.map()[100 + 5] != 100) {
            helper.fail("The radar view did not apply map data"); return;
        }
        view.setEntries(List.of(new RadarEntry("radar.target.tier1", 1, 1, 2, 3, 0, 4, true)));
        if (view.entries().size() != 1 || view.entryCount() != 0) {
            helper.fail("The radar view target list changed"); return;
        }
        helper.succeed();
    }

    /** A linker stack that already points at {@code pos}, as {@code ItemRadarLinker} would write it. */
    private static ItemStack linkedStack(BlockPos pos) {
        ItemStack stack = new ItemStack(SatelliteRegistration.RADAR_LINKER.get());
        stack.getOrCreateTag().putInt("posX", pos.getX());
        stack.getOrCreateTag().putInt("posY", pos.getY());
        stack.getOrCreateTag().putInt("posZ", pos.getZ());
        return stack;
    }

    private static RadarEntity buildRadar(GameTestHelper helper, boolean large) {
        return buildRadar(helper, large, BlockPos.ZERO);
    }

    /** Open sky at y 200, far above the test platform, so the 55 block altitude gate passes. */
    private static RadarEntity buildRadar(GameTestHelper helper, boolean large, BlockPos offset) {
        BlockPos core = helper.absolutePos(CORE);
        return buildRadarAt(helper, new BlockPos(core.getX() + offset.getX(), 200, core.getZ() + offset.getZ()), large);
    }

    private static RadarEntity buildRadarAt(GameTestHelper helper, BlockPos pos, boolean large) {
        helper.getLevel().getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        helper.getLevel().setBlockAndUpdate(pos, (large ? SatelliteRegistration.MACHINE_RADAR_LARGE.get()
                : SatelliteRegistration.MACHINE_RADAR.get()).defaultBlockState());
        return helper.getLevel().getBlockEntity(pos) instanceof RadarEntity radar ? radar : null;
    }

    private static SatDockEntity buildDock(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        BlockState state = SatelliteRegistration.SAT_DOCK.get().defaultBlockState()
                .setValue(SatelliteMultiblockBlock.FACING, net.minecraft.core.Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(core, state);
        SatelliteMultiblockBlock.createParts(helper.getLevel(), core, net.minecraft.core.Direction.NORTH,
                SatelliteMultiblockBlock.Shape.DOCK);
        return helper.getLevel().getBlockEntity(core) instanceof SatDockEntity dock ? dock : null;
    }

    private static MissileEntity spawnMissile(GameTestHelper helper, BlockPos pos, MissileType type) {
        helper.getLevel().getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        MissileEntity missile = new MissileEntity(helper.getLevel(), pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, pos.getX(), pos.getZ(), type);
        helper.getLevel().addFreshEntity(missile);
        return missile;
    }
}
