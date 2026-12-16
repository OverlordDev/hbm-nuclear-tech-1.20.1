package com.hbm.port.block.pneumatic;

import com.hbm.port.HbmPort;
import com.hbm.port.api.rtty.RORFunctionException;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import com.hbm.port.block.signals.RadioEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the pneumatic exporter RoR control (batch rtty1). */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PneumaticRttyGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static PneumaticEntity place(GameTestHelper h, BlockPos pos, Kind kind) {
        h.setBlock(pos, kind.block());
        return (PneumaticEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    @GameTest(template = "empty", batch = "rtty1")
    public static void exporterRorCommandsAndNbt(GameTestHelper h) {
        PneumaticEntity exporter = place(h, POS, Kind.EXPORTER);
        PneumaticEntity store = place(h, POS.east(), Kind.CLUTTER);
        store.air.setFill(4000);
        store.items.setItem(0, new ItemStack(Items.APPLE, 16));
        int appleId = BuiltInRegistries.ITEM.getId(Items.APPLE);
        h.assertTrue(RadioEndpoint.controller(exporter) == exporter && RadioEndpoint.controller(store) == null,
                "only the exporter is a RoR controller target");
        String[] info = exporter.getFunctionInfo();
        h.assertTrue(info.length == 5 && info[0].equals("FUN:setfilter!slot:itemid:itemmeta:amount")
                && info[2].equals("FUN:request") && info[4].equals("FUN:checkavailability!itemid:itemmeta:returnchannel"),
                "exporter function info");

        exporter.runRORFunction("FUN:setfilter", new String[]{"1", Integer.toString(appleId), "0", "4"});
        h.assertTrue(exporter.rorFilters[0][0] == (short) appleId && exporter.rorFilters[0][1] == 0
                && exporter.rorFilters[0][2] == 4, "RoR filter stored");
        h.assertTrue(!exporter.rorConfiguredMode, "setfilter alone must not switch the exporter into RoR mode");
        exporter.request(true);
        h.assertTrue(exporter.items.getItem(9).isEmpty() && exporter.delays[0] == 10,
                "manual mode ignores rorFilters until rorConfiguredMode is toggled");

        Player player = h.makeMockPlayer();
        player.setPos(Vec3.atCenterOf(exporter.getBlockPos()));
        var menu = exporter.createMenu(1, player.getInventory(), player);
        h.assertTrue(menu.clickMenuButton(player, 7) && exporter.rorConfiguredMode, "exporter GUI button 7 toggles RoR mode");
        exporter.runRORFunction("FUN:request", new String[0]);
        h.assertTrue(exporter.items.getItem(9).is(Items.APPLE) && exporter.items.getItem(9).getCount() == 4
                && store.items.getItem(0).getCount() == 12, "FUN:request pulls the RoR filter amount");
        exporter.runRORFunction("FUN:checkavailability", new String[]{Integer.toString(appleId), "0", "rtty.pneu.avail"});
        RTTYSystem.publish(h.getLevel());
        RTTYSystem.RTTYChannel avail = RTTYSystem.peek(h.getLevel(), "rtty.pneu.avail");
        h.assertTrue(avail != null && "12".equals(avail.signal), "FUN:checkavailability broadcasts availability");
        exporter.runRORFunction("FUN:setcontinuous", new String[]{"on"});
        h.assertTrue(exporter.continuous, "setcontinuous on");
        RadioEndpoint.dispatch(exporter, "setcontinuous!off");
        h.assertTrue(!exporter.continuous, "dispatch setcontinuous off");
        boolean threw = false;
        try {
            exporter.runRORFunction("FUN:setcontinuous", new String[]{"maybe"});
        } catch (RORFunctionException ex) {
            threw = true;
        }
        h.assertTrue(threw, "setcontinuous invalid boolean must throw");
        exporter.runRORFunction("FUN:requestslot", new String[]{"2"});
        h.assertTrue(exporter.delays[1] == 10, "failed requestslot sets SLOT_DELAY");
        for (String[] bad : new String[][]{{"0", Integer.toString(appleId), "0", "1"},
                {"1", Integer.toString(appleId), "0", "65"}, {"1", "-1", "0", "1"}}) {
            boolean rejected = false;
            try {
                exporter.runRORFunction("FUN:setfilter", bad);
            } catch (RORFunctionException ex) {
                rejected = true;
            }
            h.assertTrue(rejected, "setfilter range validation");
        }

        CompoundTag tag = exporter.saveWithoutMetadata();
        h.assertTrue(tag.getBoolean("rorConfiguredMode") && tag.getShort("filter_0_0") == (short) appleId
                && tag.getShort("filter_0_2") == 4 && tag.contains("continuousRequest")
                && tag.getIntArray("slotDelay").length == 9, "exporter original NBT keys");
        PneumaticEntity copy = new PneumaticEntity(exporter.getBlockPos(), exporter.getBlockState());
        copy.load(tag);
        h.assertTrue(copy.rorConfiguredMode && copy.rorFilters[0][0] == (short) appleId && copy.rorFilters[0][2] == 4
                && !copy.continuous && copy.delays[1] == 10, "exporter RoR NBT roundtrip");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rtty1")
    public static void exporterRorWholeRequestReservation(GameTestHelper h) {
        PneumaticEntity exporter = place(h, POS, Kind.EXPORTER);
        PneumaticEntity store = place(h, POS.east(), Kind.CLUTTER);
        store.air.setFill(4000);
        store.items.setItem(0, new ItemStack(Items.APPLE, 6));
        store.items.setItem(1, new ItemStack(Items.COAL, 2));
        int appleId = BuiltInRegistries.ITEM.getId(Items.APPLE);
        int coalId = BuiltInRegistries.ITEM.getId(Items.COAL);
        exporter.rorConfiguredMode = true;
        exporter.requestMode = 2;
        exporter.runRORFunction("FUN:setfilter", new String[]{"1", Integer.toString(appleId), "0", "4"});
        exporter.runRORFunction("FUN:setfilter", new String[]{"2", Integer.toString(coalId), "0", "4"});
        exporter.runRORFunction("FUN:request", new String[0]);
        h.assertTrue(exporter.items.getItem(9).isEmpty() && exporter.items.getItem(10).isEmpty() && exporter.delays[1] == 10,
                "whole request waits until every RoR filter can be satisfied");
        store.items.setItem(1, new ItemStack(Items.COAL, 4));
        exporter.runRORFunction("FUN:request", new String[0]);
        h.assertTrue(exporter.items.getItem(9).is(Items.APPLE) && exporter.items.getItem(9).getCount() == 4
                && exporter.items.getItem(10).is(Items.COAL) && exporter.items.getItem(10).getCount() == 4
                && store.items.getItem(0).getCount() == 2 && store.items.getItem(1).isEmpty(),
                "whole request pulls both RoR filter slots");
        h.succeed();
    }
}
