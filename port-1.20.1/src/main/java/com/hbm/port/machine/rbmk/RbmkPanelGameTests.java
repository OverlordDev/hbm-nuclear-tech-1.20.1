package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the stage 2a control/monitoring layer: registration values, the console's
 * 15 x 15 scan and rod control, display/console cell parity with the stage-1 column state, the
 * RTTY-fed graph/gauge/indicator/numitron, lever/keypad/terminal output, crane load/unload and
 * NBT round trips. All ticks and panel updates are driven directly.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RbmkPanelGameTests {
    private static final String TEMPLATE = "empty";
    private static final double EPS = 1.0E-6D;

    @GameTest(template = TEMPLATE)
    public static void panelRegistrationsKeepOriginalValues(GameTestHelper helper) {
        Block[] blocks = {
                RbmkPanelRegistration.RBMK_CONSOLE.get(), RbmkPanelRegistration.RBMK_CRANE_CONSOLE.get(),
                RbmkPanelRegistration.RBMK_DISPLAY.get(), RbmkPanelRegistration.RBMK_GRAPH.get(),
                RbmkPanelRegistration.RBMK_GAUGE.get(), RbmkPanelRegistration.RBMK_INDICATOR.get(),
                RbmkPanelRegistration.RBMK_NUMITRON.get(), RbmkPanelRegistration.RBMK_LEVER.get(),
                RbmkPanelRegistration.RBMK_KEYPAD.get(), RbmkPanelRegistration.RBMK_TERMINAL.get()
        };
        for (Block block : blocks) {
            if (block.defaultDestroyTime() != 3F || block.getExplosionResistance() != 30F) {
                helper.fail("Panel does not keep hardness 3 / resistance 30: " + block); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Panel is missing the pickaxe tag: " + block); return;
            }
            if (block.asItem() == Items.AIR) {
                helper.fail("Panel has no item form: " + block); return;
            }
        }
        if (RbmkPanelRegistration.RBMK_PANEL_MENU.get() == null) {
            helper.fail("RBMK panel menu was not registered"); return;
        }
        if (helper.getLevel().getBlockState(origin(helper)).getBlock() == RbmkPanelRegistration.RBMK_DISPLAY.get()) {
            helper.fail("Unexpected panel state in the empty template"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void consoleScansAndControlsStageOneRods(GameTestHelper helper) {
        RBMKDials.config.reset();
        ServerLevel level = helper.getLevel();
        RbmkSimulation simulation = RbmkSimulation.get(level);
        BlockPos base = origin(helper);

        RbmkConsoleEntity console = (RbmkConsoleEntity) place(level, base, RbmkPanelRegistration.RBMK_CONSOLE.get());
        RbmkControlManualEntity control = (RbmkControlManualEntity) place(level, base.east(2),
                RbmkRegistration.RBMK_CONTROL.get());
        RbmkRodEntity rod = (RbmkRodEntity) place(level, base.west(2), RbmkRegistration.RBMK_ROD.get());
        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        if (console == null || control == null || rod == null) {
            helper.fail("Could not create the console scan scene"); return;
        }

        console.refresh();
        int controlIndex = index(2, 0);
        int rodIndex = index(-2, 0);
        if (console.columns[controlIndex] == null || console.columns[controlIndex].type != RbmkColumnType.CONTROL) {
            helper.fail("Console did not scan the control column at +2"); return;
        }
        if (console.columns[rodIndex] == null || console.columns[rodIndex].type != RbmkColumnType.FUEL) {
            helper.fail("Console did not scan the fuel column at -2"); return;
        }
        check(helper, "console control heat", console.columns[controlIndex].data.getDouble("heat"), control.heat);
        check(helper, "console rod heat", console.columns[rodIndex].data.getDouble("heat"), rod.heat);
        if (console.columns[controlIndex].data.getShort("color") != -1) {
            helper.fail("A fresh control rod should have no colour group"); return;
        }

        CompoundTag tag = new CompoundTag();
        tag.putDouble("level", 0.5D);
        tag.putInt("sel_" + controlIndex, controlIndex);
        console.receiveControl(null, tag);
        check(helper, "console target level", control.targetLevel, 0.5D);
        simulation.tickOnce();
        check(helper, "console-commanded rod step", control.level, 0.00277D);

        CompoundTag colour = new CompoundTag();
        colour.putByte("assignColor", (byte) 2);
        colour.putIntArray("cols", new int[] {controlIndex});
        console.receiveControl(null, colour);
        if (control.color != 2) {
            helper.fail("Console did not assign the green colour group"); return;
        }

        CompoundTag az5 = new CompoundTag();
        az5.putDouble("level", 0D);
        az5.putInt("sel_" + controlIndex, controlIndex);
        console.receiveControl(null, az5);
        check(helper, "AZ-5 target", control.targetLevel, 0D);

        simulation.tickOnce();
        console.refresh();
        check(helper, "console flux buffer", console.fluxBuffer[console.fluxBuffer.length - 1], rod.lastFluxQuantity);
        if (!console.screens[0].type.equals(RbmkConsoleEntity.ScreenType.NONE)) {
            helper.fail("Console screen 0 should start off"); return;
        }
        CompoundTag screen = new CompoundTag();
        screen.putByte("toggle", (byte) 0);
        console.receiveControl(null, screen);
        if (console.screens[0].type != RbmkConsoleEntity.ScreenType.COL_TEMP) {
            helper.fail("Console screen toggle did not cycle the type"); return;
        }
        CompoundTag assign = new CompoundTag();
        assign.putByte("id", (byte) 0);
        assign.putBoolean("s" + controlIndex, true);
        assign.putBoolean("s" + rodIndex, true);
        console.receiveControl(null, assign);
        if (console.screens[0].columns.length != 2) {
            helper.fail("Console screen assignment did not keep both columns"); return;
        }
        console.refresh();
        if (console.screens[0].display == null || !console.screens[0].display.startsWith("rbmk.screen.temp=")) {
            helper.fail("Console screen did not produce the original temp display string"); return;
        }

        console.rotate();
        if (console.getXFromIndex(0) != 7 || console.getZFromIndex(0) != -7) {
            helper.fail("Console rotation lookup does not match the original 90\u00B0 table"); return;
        }
        console.rotate();
        if (console.getXFromIndex(0) != 7 || console.getZFromIndex(0) != 7) {
            helper.fail("Console rotation lookup does not match the original 180\u00B0 table"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void displayMatchesTheColumnState(GameTestHelper helper) {
        RBMKDials.config.reset();
        ServerLevel level = helper.getLevel();
        BlockPos base = origin(helper);
        RbmkRodEntity rod = (RbmkRodEntity) place(level, base, RbmkRegistration.RBMK_ROD.get());
        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_HEU235.get()));
        rod.heat = 321.5D;
        RbmkDisplayEntity display = (RbmkDisplayEntity) place(level, base.east(4),
                RbmkPanelRegistration.RBMK_DISPLAY.get());
        if (display == null) {
            helper.fail("Could not create the display"); return;
        }
        display.setTarget(base.getX(), base.getY(), base.getZ());
        display.rescan();
        int centre = 3 * 7 + 3;
        if (display.columns[centre] == null || display.columns[centre].type != RbmkColumnType.FUEL) {
            helper.fail("Display did not scan the fuel column"); return;
        }
        check(helper, "display heat", display.columns[centre].data.getDouble("heat"), 321.5D);
        if (!display.columns[centre].data.contains("enrichment")) {
            helper.fail("Display fuel column is missing the console fuel data"); return;
        }
        display.rotate();
        if (display.getXFromIndex(0) != 3 || display.getZFromIndex(0) != -3) {
            helper.fail("Display rotation lookup does not match the original table"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void graphGaugeIndicatorAndNumitronReadTheColumnValue(GameTestHelper helper) {
        RBMKDials.config.reset();
        ServerLevel level = helper.getLevel();
        BlockPos base = origin(helper);
        RbmkRodEntity rod = (RbmkRodEntity) place(level, base, RbmkRegistration.RBMK_ROD.get());
        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        rod.heat = 120.0D;

        RbmkGraphEntity graph = (RbmkGraphEntity) place(level, base.east(2), RbmkPanelRegistration.RBMK_GRAPH.get());
        RbmkGaugeEntity gauge = (RbmkGaugeEntity) place(level, base.west(2), RbmkPanelRegistration.RBMK_GAUGE.get());
        RbmkIndicatorEntity indicator = (RbmkIndicatorEntity) place(level, base.north(2),
                RbmkPanelRegistration.RBMK_INDICATOR.get());
        RbmkNumitronEntity numitron = (RbmkNumitronEntity) place(level, base.south(2),
                RbmkPanelRegistration.RBMK_NUMITRON.get());
        if (graph == null || gauge == null || indicator == null || numitron == null) {
            helper.fail("Could not create the panel value scene"); return;
        }

        graph.graphs[0].active = true;
        graph.graphs[0].rtty = "rbmk_test_graph";
        CompoundTag gaugeTag = new CompoundTag();
        gaugeTag.putByte("active", (byte) 1);
        gaugeTag.putByte("polling", (byte) 0);
        gaugeTag.putString("label0", "Column");
        gaugeTag.putString("rtty0", "rbmk_test_gauge");
        gaugeTag.putInt("color0", 0x123456);
        gaugeTag.putInt("min0", 0);
        gaugeTag.putInt("max0", 1000);
        gauge.receiveControl(null, gaugeTag);
        CompoundTag indicatorTag = new CompoundTag();
        indicatorTag.putByte("active", (byte) 1);
        indicatorTag.putString("rtty0", "rbmk_test_indicator");
        indicatorTag.putInt("color0", 0xFF0000);
        indicatorTag.putInt("min0", 0);
        indicatorTag.putInt("max0", 200);
        indicator.receiveControl(null, indicatorTag);
        CompoundTag numitronTag = new CompoundTag();
        numitronTag.putByte("active", (byte) 1);
        numitronTag.putByte("shorten_number", (byte) 1);
        numitronTag.putByte("leading_zeroes", (byte) 1);
        numitronTag.putString("label0", "Heat");
        numitronTag.putString("rtty0", "rbmk_test_numitron");
        numitron.receiveControl(null, numitronTag);

        RbmkRtty.broadcast(level, "rbmk_test_graph", Integer.toString((int) rod.heat));
        RbmkRtty.broadcast(level, "rbmk_test_gauge", Integer.toString((int) rod.heat));
        RbmkRtty.broadcast(level, "rbmk_test_indicator", Integer.toString((int) rod.heat));
        RbmkRtty.broadcast(level, "rbmk_test_numitron", Integer.toString((int) rod.heat));
        RbmkRtty.publish(level);

        graph.updateGraphs();
        gauge.periodicTick();
        indicator.periodicTick();
        numitron.periodicTick();

        if (graph.graphs[0].values[graph.graphs[0].values.length - 1] != 120L) {
            helper.fail("Graph did not record the column value"); return;
        }
        if (graph.graphs[0].minBound || graph.graphs[0].maxBound) {
            helper.fail("Graph bounds should start unset"); return;
        }
        if (gauge.gauges[0].value != 120L || gauge.gauges[0].color != 0x123456) {
            helper.fail("Gauge did not read the column value/colour"); return;
        }
        if (!indicator.indicators[0].light) {
            helper.fail("Indicator did not light inside 0..200"); return;
        }
        if (numitron.displays[0].value != 120L || !numitron.displays[0].leadingZeroes
                || !numitron.displays[0].shortenNumber) {
            helper.fail("Numitron did not read the column value/flags"); return;
        }

        RbmkRtty.broadcast(level, "rbmk_test_indicator", "500");
        RbmkRtty.publish(level);
        indicator.periodicTick();
        if (indicator.indicators[0].light) {
            helper.fail("Indicator stayed lit outside its bounds"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void leverKeypadAndTerminalSendTheirSignals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = origin(helper);
        RbmkLeverEntity lever = (RbmkLeverEntity) place(level, base, RbmkPanelRegistration.RBMK_LEVER.get());
        RbmkKeyPadEntity keypad = (RbmkKeyPadEntity) place(level, base.east(2), RbmkPanelRegistration.RBMK_KEYPAD.get());
        RbmkTerminalEntity terminal = (RbmkTerminalEntity) place(level, base.west(2),
                RbmkPanelRegistration.RBMK_TERMINAL.get());
        if (lever == null || keypad == null || terminal == null) {
            helper.fail("Could not create the signal source scene"); return;
        }

        RbmkLeverEntity.LeverUnit leverUnit = lever.levers[0];
        leverUnit.active = true;
        leverUnit.rtty = "rbmk_test_lever";
        leverUnit.commandOn = "on";
        leverUnit.commandOff = "off";
        leverUnit.click();
        for (int i = 0; i < 10; i++) lever.periodicTick();
        RbmkRtty.publish(level);
        RbmkRtty.Channel leverChannel = RbmkRtty.listen(level, "rbmk_test_lever");
        if (leverChannel == null || !"on".equals(leverChannel.signal)) {
            helper.fail("Lever did not send its on command"); return;
        }
        leverUnit.click();
        for (int i = 0; i < 10; i++) lever.periodicTick();
        RbmkRtty.publish(level);
        leverChannel = RbmkRtty.listen(level, "rbmk_test_lever");
        if (leverChannel == null || !"off".equals(leverChannel.signal)) {
            helper.fail("Lever did not send its off command"); return;
        }

        RbmkKeyPadEntity.KeyUnit key = keypad.keys[0];
        key.active = true;
        key.rtty = "rbmk_test_keypad";
        key.command = "hello";
        key.click();
        RbmkRtty.publish(level);
        RbmkRtty.Channel keyChannel = RbmkRtty.listen(level, "rbmk_test_keypad");
        if (keyChannel == null || !"hello".equals(keyChannel.signal)) {
            helper.fail("Keypad did not send its command"); return;
        }
        if (!key.isPressed || key.clickTimer != 7) {
            helper.fail("Keypad one-shot press state is wrong"); return;
        }
        for (int i = 0; i < 8; i++) keypad.periodicTick();
        if (key.isPressed) {
            helper.fail("Keypad press did not expire after the original timer"); return;
        }

        terminal.eval("chan term");
        terminal.eval("send 42");
        RbmkRtty.publish(level);
        RbmkRtty.Channel terminalChannel = RbmkRtty.listen(level, "term");
        if (terminalChannel == null || !"42".equals(terminalChannel.signal)) {
            helper.fail("Terminal send did not reach the channel"); return;
        }
        terminal.eval("start 7");
        terminal.periodicTick();
        RbmkRtty.publish(level);
        terminalChannel = RbmkRtty.listen(level, "term");
        if (terminalChannel == null || !"7".equals(terminalChannel.signal)) {
            helper.fail("Terminal repeat did not reach the channel"); return;
        }
        terminal.eval("stop");
        terminal.eval("horse");
        if (!"Horse.".equals(terminal.history[0])) {
            helper.fail("Terminal history did not keep the original command replies"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void craneLoadsAndUnloadsAStageOneRod(GameTestHelper helper) {
        RBMKDials.config.reset();
        ServerLevel level = helper.getLevel();
        BlockPos base = origin(helper);
        RbmkRodEntity rod = (RbmkRodEntity) place(level, base, RbmkRegistration.RBMK_ROD.get());
        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_HEU235.get()));
        RbmkCraneConsoleEntity crane = (RbmkCraneConsoleEntity) place(level, base.east(4),
                RbmkPanelRegistration.RBMK_CRANE_CONSOLE.get());
        if (crane == null) {
            helper.fail("Could not create the crane console"); return;
        }
        crane.setTarget(base.getX(), base.getY(), base.getZ());
        if (!crane.setUpCrane || crane.centerY != base.getY() + RBMKDials.getColumnHeight(level) + 1) {
            helper.fail("Crane target arithmetic is wrong"); return;
        }
        if (crane.getColumnAtPos() != rod) {
            helper.fail("Crane did not find the stage-1 column below its centre"); return;
        }

        crane.requestLoad();
        for (int i = 0; i < 26; i++) crane.periodicTick();
        if (!crane.hasItemLoaded() || !rod.getRod().isEmpty()) {
            helper.fail("Crane did not unload the rod into its holder"); return;
        }

        crane.requestLoad();
        for (int i = 0; i < 26; i++) crane.periodicTick();
        if (crane.hasItemLoaded() || rod.getRod().isEmpty()) {
            helper.fail("Crane did not load the rod back into the column"); return;
        }
        if (rod.getRod().getItem() != RbmkItems.RBMK_FUEL_HEU235.get()) {
            helper.fail("Crane loaded the wrong rod"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void panelNbtRoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = origin(helper);
        RbmkConsoleEntity console = (RbmkConsoleEntity) place(level, base, RbmkPanelRegistration.RBMK_CONSOLE.get());
        RbmkGraphEntity graph = (RbmkGraphEntity) place(level, base.east(2), RbmkPanelRegistration.RBMK_GRAPH.get());
        RbmkGaugeEntity gauge = (RbmkGaugeEntity) place(level, base.west(2), RbmkPanelRegistration.RBMK_GAUGE.get());
        RbmkTerminalEntity terminal = (RbmkTerminalEntity) place(level, base.north(2),
                RbmkPanelRegistration.RBMK_TERMINAL.get());
        if (console == null || graph == null || gauge == null || terminal == null) {
            helper.fail("Could not create the NBT scene"); return;
        }

        console.setTarget(base.getX() + 3, base.getY() + 1, base.getZ() - 2);
        console.rotate();
        console.screens[0].type = RbmkConsoleEntity.ScreenType.FUEL_TEMP;
        console.screens[0].columns = new Integer[] {12, 200};
        graph.graphs[0].active = true;
        graph.graphs[0].polling = true;
        graph.graphs[0].label = "Flux";
        graph.graphs[0].rtty = "chan";
        graph.graphs[0].min = -5L;
        graph.graphs[0].minBound = true;
        graph.graphs[0].max = 500L;
        graph.graphs[0].maxBound = true;
        graph.graphs[0].pushValue(77L);
        gauge.gauges[2].label = "Core";
        gauge.gauges[2].rtty = "core";
        gauge.gauges[2].color = 0xABCDEF;
        gauge.gauges[2].min = 20L;
        gauge.gauges[2].max = 900L;
        gauge.gauges[2].value = 456L;
        terminal.channel = "test";
        terminal.repeatCmd = "start 1";
        terminal.push("line one");
        terminal.push("line two");

        CompoundTag consoleTag = console.saveWithoutMetadata();
        RbmkConsoleEntity consoleCopy = new RbmkConsoleEntity(console.getBlockPos().offset(0, 3, 0), console.getBlockState());
        consoleCopy.load(consoleTag);
        if (consoleCopy.getTargetX() != base.getX() + 3 || consoleCopy.getTargetY() != base.getY() + 1
                || consoleCopy.getTargetZ() != base.getZ() - 2) {
            helper.fail("Console target did not survive NBT"); return;
        }
        if (consoleCopy.getRotation() != 1 || consoleCopy.screens[0].type != RbmkConsoleEntity.ScreenType.FUEL_TEMP
                || consoleCopy.screens[0].columns.length != 2 || consoleCopy.screens[0].columns[1] != 200) {
            helper.fail("Console screens did not survive NBT"); return;
        }

        CompoundTag graphTag = graph.saveWithoutMetadata();
        RbmkGraphEntity graphCopy = new RbmkGraphEntity(graph.getBlockPos().offset(0, 3, 0), graph.getBlockState());
        graphCopy.load(graphTag);
        RbmkGraphEntity.GraphUnit graphUnit = graphCopy.graphs[0];
        if (!graphUnit.active || !graphUnit.polling || !"Flux".equals(graphUnit.label) || !"chan".equals(graphUnit.rtty)
                || !graphUnit.minBound || graphUnit.min != -5L || !graphUnit.maxBound || graphUnit.max != 500L
                || graphUnit.values[graphUnit.values.length - 1] != 77L) {
            helper.fail("Graph unit did not survive NBT"); return;
        }

        CompoundTag gaugeTag = gauge.saveWithoutMetadata();
        RbmkGaugeEntity gaugeCopy = new RbmkGaugeEntity(gauge.getBlockPos().offset(0, 3, 0), gauge.getBlockState());
        gaugeCopy.load(gaugeTag);
        RbmkGaugeEntity.GaugeUnit gaugeUnit = gaugeCopy.gauges[2];
        if (!"Core".equals(gaugeUnit.label) || !"core".equals(gaugeUnit.rtty) || gaugeUnit.color != 0xABCDEF
                || gaugeUnit.min != 20L || gaugeUnit.max != 900L || gaugeUnit.value != 456L) {
            helper.fail("Gauge unit did not survive NBT"); return;
        }

        CompoundTag terminalTag = terminal.saveWithoutMetadata();
        RbmkTerminalEntity terminalCopy = new RbmkTerminalEntity(terminal.getBlockPos().offset(0, 3, 0), terminal.getBlockState());
        terminalCopy.load(terminalTag);
        if (!"test".equals(terminalCopy.channel) || !"start 1".equals(terminalCopy.repeatCmd)
                || !"line two".equals(terminalCopy.history[0]) || !"line one".equals(terminalCopy.history[1])) {
            helper.fail("Terminal state did not survive NBT"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static BlockPos origin(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(1, 1, 1));
    }

    private static net.minecraft.world.level.block.entity.BlockEntity place(ServerLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        return level.getBlockEntity(pos);
    }

    private static int index(int rx, int rz) {
        return (rz + 7) * 15 + (rx + 7);
    }

    private static void check(GameTestHelper helper, String what, double actual, double expected) {
        if (Math.abs(actual - expected) > EPS) helper.fail(what + " is " + actual + ", expected " + expected);
    }
}
