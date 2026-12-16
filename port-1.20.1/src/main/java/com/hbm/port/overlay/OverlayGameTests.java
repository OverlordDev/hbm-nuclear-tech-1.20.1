package com.hbm.port.overlay;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.crate.Crate2Registration;
import com.hbm.port.block.crane.CraneRegistration;
import com.hbm.port.block.crane.CraneSplitterEntity;
import com.hbm.port.block.drone.DroneRegistration;
import com.hbm.port.block.drone.WaypointEntity;
import com.hbm.port.block.fluidvalves.FlowControlPumpEntity;
import com.hbm.port.block.fluidvalves.FluidCounterValveEntity;
import com.hbm.port.block.fluidvalves.FluidValveEntity;
import com.hbm.port.block.fluidvalves.FluidValvesRegistration;
import com.hbm.port.block.signals.RadioEntity;
import com.hbm.port.block.signals.SignalsRegistration;
import com.hbm.port.machine.autosawicf.AutosawEntity;
import com.hbm.port.machine.autosawicf.AutosawIcfRegistration;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.battery.BatterySocketEntity;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.boiler.HeatBoilerEntity;
import com.hbm.port.machine.converters.ConverterHeRfEntity;
import com.hbm.port.machine.converters.ConverterRegistration;
import com.hbm.port.machine.converters.ConverterRfHeEntity;
import com.hbm.port.machine.deuterium.DeuteriumExtractorEntity;
import com.hbm.port.machine.deuterium.DeuteriumRegistration;
import com.hbm.port.machine.industrial.IndustrialBoilerEntity;
import com.hbm.port.machine.industrial.IndustrialRegistration;
import com.hbm.port.pollution.PollutionDetectorItem;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.api.fluid.trait.PollutionType;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OverlayGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static final class HeldOverlayItem extends Item implements ILookOverlay {
        HeldOverlayItem() {
            super(new Item.Properties());
        }

        @Override
        public OverlayData printHook(net.minecraft.world.level.Level level, BlockPos pos) {
            return OverlayData.standard("Held", List.of("sentinel"));
        }
    }

    private static ItemStack allocateHeldStack() {
        try {
            var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            sun.misc.Unsafe unsafe = (sun.misc.Unsafe) field.get(null);
            Item held = (Item) unsafe.allocateInstance(HeldOverlayItem.class);
            // Forge's ItemStack.getItem() reads the holder delegate, not the item field,
            // so swap the value inside the real diamond stack's delegate.
            ItemStack stack = new ItemStack(Items.DIAMOND);
            var delegateField = ItemStack.class.getDeclaredField("delegate");
            delegateField.setAccessible(true);
            Object delegate = delegateField.get(stack);
            var valueField = delegate.getClass().getDeclaredField("value");
            valueField.setAccessible(true);
            valueField.set(delegate, held);
            var itemField = ItemStack.class.getDeclaredField("item");
            itemField.setAccessible(true);
            itemField.set(stack, held);
            return stack;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Undo {@link #allocateHeldStack()}: the registry holder for diamond is shared state. */
    private static void restoreHeldStack(ItemStack stack) {
        try {
            var delegateField = ItemStack.class.getDeclaredField("delegate");
            delegateField.setAccessible(true);
            Object delegate = delegateField.get(stack);
            var valueField = delegate.getClass().getDeclaredField("value");
            valueField.setAccessible(true);
            valueField.set(delegate, Items.DIAMOND);
            var itemField = ItemStack.class.getDeclaredField("item");
            itemField.setAccessible(true);
            itemField.set(stack, Items.DIAMOND);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void eq(GameTestHelper h, Object expected, Object actual, String what) {
        if (!expected.equals(actual)) h.fail(what + ": expected <" + expected + "> got <" + actual + ">");
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void formatHelpersMatchOriginal(GameTestHelper h) {
        eq(h, "999", LookOverlayFormat.shortNumber(999), "short below 1k");
        eq(h, "1.0k", LookOverlayFormat.shortNumber(1000), "short 1k");
        eq(h, "1.5k", LookOverlayFormat.shortNumber(1500), "short 1.5k");
        eq(h, "1.0M", LookOverlayFormat.shortNumber(1_000_000L), "short 1M");
        eq(h, "2.5G", LookOverlayFormat.shortNumber(2_500_000_000L), "short 2.5G");
        eq(h, "-150.0k", LookOverlayFormat.shortNumber(-150_000L), "short negative edge");
        eq(h, "1,234,567", LookOverlayFormat.format(1234567L), "grouped format");
        eq(h, 16711680, LookOverlayFormat.parseColorPrefix("&[16711680&]Hello").color(), "color prefix parse");
        eq(h, "Hello", LookOverlayFormat.parseColorPrefix("&[16711680&]Hello").text(), "color prefix text");
        eq(h, 0xFFFFFF, LookOverlayFormat.parseColorPrefix("plain").color(), "plain line defaults white");
        eq(h, "&[8355584&]50.0%", LookOverlayFormat.percentLine(0.5D), "battery percent line");
        eq(h, "&[16711680&]133.33%", LookOverlayFormat.heatPercentLine(400, 300), "heat percent over 100");
        eq(h, 0xff0000, LookOverlayFormat.blinkColor(0L), "blink first half second");
        eq(h, 0xffff00, LookOverlayFormat.blinkColor(600L), "blink second half second");
        eq(h, "\u00a7a-> \u00a7rWater: 5/10mB", LookOverlayFormat.tankLine(true, "Water", 5, 10), "tank arrow line");
        eq(h, "\u00a7c<- \u00a7rSteam: 1,000 / 2,000mB",
                LookOverlayFormat.tankLineFormatted(false, "Steam", 1000, 2000), "formatted tank line");
        eq(h, "\u00a7a[ \u00a7r" + "\u258f".repeat(25) + "\u00a7a ]",
                LookOverlayFormat.progressBar(0, 100), "sawmill bar at zero");
        String bar = LookOverlayFormat.progressBar(50, 100);
        if (!bar.startsWith("\u00a7a[ ") || bar.indexOf("\u00a7r") != 4 + 13) {
            h.fail("sawmill bar limiter should sit at cell 13, got " + bar);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void fluidValveOverlayAndHeldItemPriority(GameTestHelper h) {
        h.setBlock(POS, FluidValvesRegistration.FLUID_VALVE.get());
        FluidValveEntity valve = (FluidValveEntity) h.getBlockEntity(POS);
        valve.setFluidType(HbmFluids.WATER);
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null) { h.fail("fluid valve produced no overlay"); return; }
        eq(h, 0xffff00, data.titleColor(), "standard title color");
        eq(h, 0x404000, data.backgroundColor(), "standard background color");
        String line = data.lines().get(0);
        if (!line.startsWith("&[" + HbmFluids.WATER.getColor() + "&]")) {
            h.fail("valve line should carry the fluid colour prefix, got " + line);
        }
        if (!line.endsWith(Component.translatableWithFallback(HbmFluids.WATER.getUnlocalizedName(), "WATER").getString())) {
            h.fail("valve line should end with the fluid name, got " + line);
        }
        // Held ILookOverlay item wins over the block, like the original handler.
        // Registries are frozen by test time, so the probe item is allocated without its
        // constructor; printHook does not touch item state.
        ItemStack heldStack = allocateHeldStack();
        OverlayData held = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS), heldStack);
        restoreHeldStack(heldStack);
        if (held == null || !held.title().equals("Held") || !held.lines().equals(List.of("sentinel"))) {
            h.fail("held overlay item should win over the block provider");
        }
        OverlayData plain = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS), new ItemStack(Items.DIAMOND));
        if (plain == null || plain.title().equals("Held")) {
            h.fail("plain held item should fall through to the block provider");
        }
        if (LookOverlayProviders.isOverlayItem(Items.DIAMOND)) {
            h.fail("plain item must not be an overlay item");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void counterValveAndFlowPumpOverlays(GameTestHelper h) {
        h.setBlock(POS, FluidValvesRegistration.FLUID_COUNTER_VALVE.get());
        FluidCounterValveEntity counter = (FluidCounterValveEntity) h.getBlockEntity(POS);
        CompoundTag tag = new CompoundTag();
        tag.putLong("counter", 42L);
        counter.load(tag);
        counter.setFluidType(HbmFluids.WATER);
        OverlayData counterData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (counterData == null || counterData.lines().size() != 2) { h.fail("counter valve overlay missing"); return; }
        eq(h, "Counter: 42", counterData.lines().get(1), "counter line");

        BlockPos pumpPos = POS.offset(2, 0, 0);
        h.setBlock(pumpPos, FluidValvesRegistration.FLOW_CONTROL_PUMP.get());
        if (!(h.getBlockEntity(pumpPos) instanceof FlowControlPumpEntity pump)) {
            h.fail("flow control pump entity missing at " + pumpPos); return;
        }
        pump.tank.setTankType(HbmFluids.WATER);
        pump.tank.setFill(50);
        pump.bufferSize = 100;
        pump.redstone = true;
        OverlayData pumpData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(pumpPos));
        if (pumpData == null || pumpData.lines().size() != 4) { h.fail("flow pump overlay missing"); return; }
        if (!pumpData.lines().get(0).contains(" (0 PU): 100mB/t\u00a7c ->")) {
            h.fail("flow pump first line wrong: " + pumpData.lines().get(0));
        }
        eq(h, "Priority: " + LookOverlayFormat.YELLOW + pump.priority.name(), pumpData.lines().get(1), "priority line");
        eq(h, "\u00a7cDisabled by redstone", pumpData.lines().get(2), "redstone line");
        eq(h, "50mB buffered", pumpData.lines().get(3), "buffered line");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void autosawOverlay(GameTestHelper h) {
        h.setBlock(POS, AutosawIcfRegistration.MACHINE_AUTOSAW.get());
        AutosawEntity saw = (AutosawEntity) h.getBlockEntity(POS);
        saw.tank.setFill(37);
        saw.isSuspended = true;
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null || data.lines().size() != 2) { h.fail("autosaw overlay missing"); return; }
        if (!data.lines().get(0).endsWith(": 37/100mB")) h.fail("autosaw tank line wrong: " + data.lines().get(0));
        eq(h, "\u00a7c! Suspended !", data.lines().get(1), "autosaw suspended line");
        saw.isSuspended = false;
        OverlayData live = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (live == null || live.lines().size() != 1) { h.fail("live autosaw should show only the tank line"); return; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void boilerOverlays(GameTestHelper h) {
        h.setBlock(POS, BoilerRegistration.MACHINE_BOILER.get());
        HeatBoilerEntity boiler = (HeatBoilerEntity) h.getBlockEntity(POS);
        boiler.heat = 1234567;
        boiler.tanks[0].setTankType(HbmFluids.WATER);
        boiler.tanks[0].setFill(1000);
        boiler.tanks[1].setTankType(HbmFluids.STEAM);
        boiler.tanks[1].setFill(2000);
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null || data.lines().size() != 3) { h.fail("heat boiler overlay missing"); return; }
        eq(h, "1,234,567TU", data.lines().get(0), "boiler heat line");
        if (!data.lines().get(1).startsWith("\u00a7a-> \u00a7r") || !data.lines().get(1).endsWith(": 1,000 / " + LookOverlayFormat.format(boiler.tanks[0].getMaxFill()) + "mB")) {
            h.fail("boiler input line wrong: " + data.lines().get(1));
        }
        if (!data.lines().get(2).startsWith("\u00a7c<- \u00a7r") || !data.lines().get(2).endsWith(": 2,000 / " + LookOverlayFormat.format(boiler.tanks[1].getMaxFill()) + "mB")) {
            h.fail("boiler output line wrong: " + data.lines().get(2));
        }

        BlockPos industrialPos = POS.offset(2, 0, 0);
        h.setBlock(industrialPos, IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER);
        IndustrialBoilerEntity industrial = (IndustrialBoilerEntity) h.getBlockEntity(industrialPos);
        industrial.heat = 42;
        OverlayData industrialData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(industrialPos));
        if (industrialData == null) { h.fail("industrial boiler overlay missing"); return; }
        eq(h, "42TU", industrialData.lines().get(0), "industrial boiler heat line");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void deuteriumOverlay(GameTestHelper h) {
        h.setBlock(POS, DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get());
        DeuteriumExtractorEntity extractor = (DeuteriumExtractorEntity) h.getBlockEntity(POS);
        extractor.power = 100;
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null || data.lines().size() != 3) { h.fail("extractor overlay missing"); return; }
        eq(h, "\u00a7cPower: 100HE", data.lines().get(0), "low-power line is red");
        if (!data.lines().get(1).startsWith("\u00a7a-> \u00a7r") || !data.lines().get(2).startsWith("\u00a7c<- \u00a7r")) {
            h.fail("extractor tank arrows wrong: " + data.lines());
        }

        BlockPos towerPos = POS.offset(2, 0, 0);
        h.setBlock(towerPos, DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get());
        DeuteriumExtractorEntity tower = (DeuteriumExtractorEntity) h.getBlockEntity(towerPos);
        tower.power = 6000;
        OverlayData towerData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(towerPos));
        if (towerData == null) { h.fail("tower overlay missing"); return; }
        eq(h, "\u00a7aPower: 6.0kHE", towerData.lines().get(0), "powered tower line is green");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void batteryAndSocketOverlays(GameTestHelper h) {
        h.setBlock(POS, BatteryRegistration.MACHINE_BATTERY.get());
        BatteryEntity battery = (BatteryEntity) h.getBlockEntity(POS);
        battery.power = 500_000L;
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null || data.lines().size() != 2) { h.fail("battery overlay missing"); return; }
        eq(h, "500.0k / 1.0MHE", data.lines().get(0), "battery power line");
        eq(h, "&[8355584&]50.0%", data.lines().get(1), "battery percent line");

        BlockPos socketPos = POS.offset(2, 0, 0);
        h.setBlock(socketPos, BatteryRegistration.MACHINE_BATTERY_SOCKET.get());
        BatterySocketEntity socket = (BatterySocketEntity) h.getBlockEntity(socketPos);
        if (LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(socketPos)) != null) {
            h.fail("empty socket should produce no overlay, like the original null syncStack");
        }
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, new ItemStack(Items.DIAMOND));
        socket.syncPower = 250L;
        socket.syncMaxPower = 1000L;
        OverlayData socketData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(socketPos));
        if (socketData == null) { h.fail("socket overlay missing"); return; }
        eq(h, "Diamond", socketData.title(), "socket title is the battery stack name");
        eq(h, "250 / 1.0kHE", socketData.lines().get(0), "socket power line");
        eq(h, "&[12533504&]25.0%", socketData.lines().get(1), "socket percent line");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void converterAndCraneOverlays(GameTestHelper h) {
        h.setBlock(POS, ConverterRegistration.MACHINE_CONVERTER_HE_RF.get());
        ConverterHeRfEntity heRf = (ConverterHeRfEntity) h.getBlockEntity(POS);
        heRf.power = 1500L;
        heRf.storage.setEnergyStored(2000);
        OverlayData heRfData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (heRfData == null || heRfData.lines().size() != 2) { h.fail("HE->RF overlay missing"); return; }
        eq(h, LookOverlayFormat.GREEN + "-> " + LookOverlayFormat.RESET + "1.5kHE", heRfData.lines().get(0), "HE out line");
        eq(h, LookOverlayFormat.RED + "<- " + LookOverlayFormat.RESET + "2.0kRF", heRfData.lines().get(1), "RF in line");

        BlockPos rfPos = POS.offset(2, 0, 0);
        h.setBlock(rfPos, ConverterRegistration.MACHINE_CONVERTER_RF_HE.get());
        ConverterRfHeEntity rfHe = (ConverterRfHeEntity) h.getBlockEntity(rfPos);
        rfHe.power = 3000L;
        rfHe.storage.setEnergyStored(2500);
        OverlayData rfHeData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(rfPos));
        if (rfHeData == null) { h.fail("RF->HE overlay missing"); return; }
        eq(h, LookOverlayFormat.GREEN + "-> " + LookOverlayFormat.RESET + "2.5kRF", rfHeData.lines().get(0), "RF out line");
        eq(h, LookOverlayFormat.RED + "<- " + LookOverlayFormat.RESET + "3.0kHE", rfHeData.lines().get(1), "HE in line");

        BlockPos cranePos = POS.offset(0, 0, 2);
        h.setBlock(cranePos, CraneRegistration.CRANE_SPLITTER.get());
        CraneSplitterEntity splitter = (CraneSplitterEntity) h.getBlockEntity(cranePos);
        splitter.leftRatio = 2;
        splitter.rightRatio = 5;
        OverlayData craneData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(cranePos));
        if (craneData == null) { h.fail("crane splitter overlay missing"); return; }
        eq(h, "Splitter ratio: 2:5", craneData.lines().get(0), "splitter ratio line");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void droneOverlaysLinesAndLinkerHud(GameTestHelper h) {
        h.setBlock(POS.below(), Blocks.STONE);
        h.setBlock(POS, net.minecraftforge.registries.ForgeRegistries.BLOCKS
                .getValue(new net.minecraft.resources.ResourceLocation(HbmPort.MOD_ID, "drone_waypoint")));
        if (!(h.getBlockEntity(POS) instanceof WaypointEntity.Transport waypoint)) {
            h.fail("transport waypoint entity missing"); return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("height", 9);
        tag.putIntArray("pos", new int[] {10, 64, 20});
        waypoint.load(tag);
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null || data.lines().size() != 2) { h.fail("waypoint overlay missing"); return; }
        eq(h, "Waypoint distance: 9", data.lines().get(0), "waypoint height line");
        eq(h, "Next waypoint: 10 / 64 / 20", data.lines().get(1), "waypoint next line");
        DroneLines.Line line = DroneLines.waypointLine(waypoint.getPoint(), 10, 64, 20);
        if (line == null || line.color() != 0x0000ff) { h.fail("waypoint line data wrong"); return; }
        if (Math.abs(line.to().x - 10.5) > 1e-9 || Math.abs(line.to().y - 64.5) > 1e-9 || Math.abs(line.to().z - 20.5) > 1e-9) {
            h.fail("waypoint line should end at the centred next waypoint, got " + line.to());
        }

        BlockPos cratePos = POS.offset(2, 0, 0);
        h.setBlock(cratePos, Crate2Registration.DRONE.get());
        var crate = (com.hbm.port.block.crate.DroneCrateEntity) h.getBlockEntity(cratePos);
        if (LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(cratePos)) != null) {
            h.fail("unlinked drone crate should produce no overlay");
        }
        crate.nextX = 3;
        crate.nextY = 70;
        crate.nextZ = -2;
        OverlayData crateData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(cratePos));
        if (crateData == null) { h.fail("linked crate overlay missing"); return; }
        eq(h, "Next waypoint: 3 / 70 / -2", crateData.lines().get(0), "crate next line");
        DroneLines.Line crateLine = DroneLines.crateLine(crate.getPoint(), crate.nextX, crate.nextY, crate.nextZ);
        if (crateLine == null || crateLine.color() != 0x00ffff) { h.fail("crate line colour should be cyan"); return; }

        ItemStack linker = new ItemStack(DroneRegistration.LINKER.get());
        if (DroneLinkerHud.line(linker) != null) { h.fail("linker without tag must show nothing"); return; }
        CompoundTag linkerTag = linker.getOrCreateTag();
        linkerTag.putInt("x", 1);
        linkerTag.putInt("y", 2);
        linkerTag.putInt("z", 3);
        if (!DroneLinkerHud.isLinker(linker)) { h.fail("linker stack not recognised"); return; }
        eq(h, "Prev pos: 1 / 2 / 3", DroneLinkerHud.line(linker), "linker HUD line");
        eq(h, InformHud.ID_DRONE, 4, "drone inform slot");
        eq(h, DroneLinkerHud.MILLIS, 1000, "drone HUD duration");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void radioTorchOverlays(GameTestHelper h) {
        // Controller
        RadioEntity controller = placeRadio(h, SignalsRegistration.Kind.CONTROLLER, POS);
        CompoundTag controllerTag = new CompoundTag();
        controllerTag.putString("c", "chan.ctl");
        controller.load(controllerTag);
        OverlayData controllerData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (controllerData == null) { h.fail("controller overlay missing"); return; }
        eq(h, "\u00a7bFreq: chan.ctl", controllerData.lines().get(0), "controller freq line");

        // Logic: freq + signal
        BlockPos logicPos = POS.offset(2, 0, 0);
        RadioEntity logic = placeRadio(h, SignalsRegistration.Kind.LOGIC, logicPos);
        CompoundTag logicTag = new CompoundTag();
        logicTag.putString("c", "chan.logic");
        logicTag.putInt("l", 7);
        logic.load(logicTag);
        OverlayData logicData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(logicPos));
        if (logicData == null || logicData.lines().size() != 2) { h.fail("logic overlay missing"); return; }
        eq(h, "\u00a7bFreq: chan.logic", logicData.lines().get(0), "logic freq line");
        eq(h, "\u00a7cSignal: 7", logicData.lines().get(1), "logic signal line");

        // Counter: only non-empty channels produce pairs
        BlockPos counterPos = POS.offset(0, 0, 2);
        RadioEntity counter = placeRadio(h, SignalsRegistration.Kind.COUNTER, counterPos);
        CompoundTag counterTag = new CompoundTag();
        counterTag.putString("c0", "chan.a");
        counterTag.putInt("l0", 76);
        counterTag.putString("c2", "chan.c");
        counterTag.putInt("l2", 3);
        counter.load(counterTag);
        OverlayData counterData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(counterPos));
        if (counterData == null || counterData.lines().size() != 4) { h.fail("counter overlay missing"); return; }
        eq(h, "\u00a7bFreq 1: chan.a", counterData.lines().get(0), "counter freq 1");
        eq(h, "\u00a7cSignal 1: 76", counterData.lines().get(1), "counter signal 1");
        eq(h, "\u00a7bFreq 3: chan.c", counterData.lines().get(2), "counter freq 3");

        // Reader: channel: name pairs, empty pairs skipped
        BlockPos readerPos = POS.offset(2, 0, 2);
        RadioEntity reader = placeRadio(h, SignalsRegistration.Kind.READER, readerPos);
        CompoundTag readerTag = new CompoundTag();
        readerTag.putString("c1", "chan.pressure");
        readerTag.putString("n1", "Pressure");
        reader.load(readerTag);
        OverlayData readerData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(readerPos));
        if (readerData == null || readerData.lines().size() != 1) { h.fail("reader overlay missing"); return; }
        eq(h, "\u00a7bchan.pressure: Pressure", readerData.lines().get(0), "reader line");
        h.succeed();
    }

    private static RadioEntity placeRadio(GameTestHelper h, SignalsRegistration.Kind kind, BlockPos pos) {
        h.setBlock(pos.below(), Blocks.REDSTONE_BLOCK);
        h.setBlock(pos, kind.block.get());
        return (RadioEntity) h.getBlockEntity(pos);
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void pollutionDetectorThreeInformLines(GameTestHelper h) {
        var level = h.getLevel();
        PollutionHandler.clear(level);
        BlockPos pos = new BlockPos(1, 64, 1);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.SOOT, 1.2345F);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.POISON, 0.5F);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.HEAVYMETAL, 12.3456F);
        List<Component> lines = PollutionDetectorItem.lines(level, pos);
        if (lines.size() != 3) { h.fail("detector must produce exactly three inform lines"); return; }
        if (!lines.get(0).getString().endsWith(": 1.23")) h.fail("soot line wrong: " + lines.get(0).getString());
        if (!lines.get(1).getString().endsWith(": 0.5")) h.fail("poison line wrong: " + lines.get(1).getString());
        if (!lines.get(2).getString().endsWith(": 12.34")) h.fail("heavy metal line wrong: " + lines.get(2).getString());
        eq(h, InformHud.ID_POLLUTION_SOOT, 100, "soot inform slot");
        eq(h, InformHud.ID_POLLUTION_POISON, 101, "poison inform slot");
        eq(h, InformHud.ID_POLLUTION_HEAVYMETAL, 102, "heavy metal inform slot");
        eq(h, InformHud.POLLUTION_MILLIS, 4000, "pollution inform duration");
        PollutionHandler.clear(level);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void gasInformSyncAndClientState(GameTestHelper h) {
        if (!OverlayRegistration.isRegistered()) { h.fail("overlay registration did not self-run"); return; }
        if (!InformNetwork.isRegistered()) { h.fail("inform channel not registered"); return; }
        eq(h, InformHud.ID_GAS_HAZARD, 12, "gas hazard inform slot");
        eq(h, InformHud.GAS_HAZARD_MILLIS, 3000, "gas hazard duration");

        InformMessage message = new InformMessage(InformHud.asbestosLine(), InformHud.ID_GAS_HAZARD, 3000);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        message.encode(buffer);
        InformMessage decoded = new InformMessage(buffer);
        eq(h, decoded.id(), 12, "wire id round trip");
        eq(h, decoded.millis(), 3000, "wire millis round trip");
        eq(h, Component.Serializer.toJson(decoded.text()), Component.Serializer.toJson(message.text()), "wire text round trip");

        InformClientState.clear();
        InformClientState.push(InformHud.asbestosLine(), InformHud.ID_GAS_HAZARD, 3000, 1000L);
        InformClientState.push(InformHud.coalDustLine(), InformHud.ID_GAS_HAZARD, 3000, 1100L);
        var active = InformClientState.active(1200L);
        if (active.size() != 1) { h.fail("same-id push must replace, got " + active.size()); return; }
        if (!active.get(0).text().getString().equals(InformHud.coalDustLine().getString())) {
            h.fail("replacement entry should be the coal dust line");
        }
        if (!InformClientState.active(4101L).isEmpty()) { h.fail("entries must expire at start + millis"); return; }

        var player = h.makeMockPlayer();
        com.hbm.port.block.gases.GasExposure.setAsbestos(player, 123);
        com.hbm.port.block.gases.GasExposure.incrementAsbestos(player, 1);
        eq(h, com.hbm.port.block.gases.GasExposure.getAsbestos(player), 124, "gas counter still increments");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void foundryOutletAndDrainOverlays(GameTestHelper h) {
        h.setBlock(POS, ConverterRegistration.MACHINE_DRAIN.get());
        var drain = (com.hbm.port.machine.converters.MachineDrainEntity) h.getBlockEntity(POS);
        drain.tank.setTankType(HbmFluids.WATER);
        drain.tank.setFill(25);
        OverlayData drainData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (drainData == null || drainData.lines().size() != 1) { h.fail("drain overlay missing"); return; }
        if (!drainData.lines().get(0).startsWith("\u00a7a-> \u00a7r") || !drainData.lines().get(0).endsWith(": 25/" + drain.tank.getMaxFill() + "mB")) {
            h.fail("drain line wrong: " + drainData.lines().get(0));
        }

        BlockPos outletPos = POS.offset(2, 0, 0);
        h.setBlock(outletPos, com.hbm.port.machine.foundry.FoundryRegistration.FOUNDRY_OUTLET);
        var outlet = (com.hbm.port.machine.foundry.FoundryOutletEntity) h.getBlockEntity(outletPos);
        outlet.filter = com.hbm.port.machine.foundry.MoltenMaterials.IRON;
        outlet.invertFilter = true;
        outlet.invertRedstone = true;
        OverlayData outletData = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(outletPos));
        if (outletData == null || outletData.lines().size() != 3) { h.fail("foundry outlet overlay missing"); return; }
        eq(h, 0xFF4000, outletData.titleColor(), "foundry title color");
        eq(h, 0x401000, outletData.backgroundColor(), "foundry background color");
        if (!outletData.lines().get(0).startsWith("\u00a7eFilter: ")) {
            h.fail("foundry filter line wrong: " + outletData.lines().get(0));
        }
        eq(h, "\u00a7eFilter inverted", outletData.lines().get(1), "filter inverted line");
        eq(h, "\u00a74Redstone inverted", outletData.lines().get(2), "redstone inverted line");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "overlay1")
    public static void industrialGeneratorMemorial(GameTestHelper h) {
        h.setBlock(POS, IndustrialRegistration.MACHINE_INDUSTRIAL_GENERATOR);
        OverlayData data = LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS));
        if (data == null) { h.fail("generator memorial overlay missing"); return; }
        eq(h, "Industrial Generator Memorial", data.title(), "memorial title");
        eq(h, 0xff8000, data.titleColor(), "memorial title color");
        eq(h, 0x804000, data.backgroundColor(), "memorial background color");
        eq(h, "In memory of all that we have lost", data.lines().get(0), "memorial line");
        if (LookOverlayProviders.dataFor(h.getLevel(), h.absolutePos(POS.offset(2, 0, 0))) != null) {
            h.fail("air/stone without a provider entity must produce no overlay");
        }
        h.succeed();
    }
}
