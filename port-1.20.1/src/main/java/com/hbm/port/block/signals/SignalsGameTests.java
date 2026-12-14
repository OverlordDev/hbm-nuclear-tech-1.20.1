package com.hbm.port.block.signals;

import com.hbm.port.HbmPort;
import com.hbm.port.block.signals.SignalsRegistration.Kind;
import com.hbm.port.machine.rbmk.RbmkControlManualEntity;
import com.hbm.port.machine.rbmk.RbmkRegistration;
import com.hbm.port.machine.rbmk.RbmkRtty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SignalsGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static RadioEntity place(GameTestHelper h, Kind kind, Block base) {
        h.setBlock(POS.below(), base);
        h.setBlock(POS, kind.block.get());
        RadioEntity radio = (RadioEntity) h.getBlockEntity(POS);
        h.assertTrue(radio.getBlockState().canSurvive(h.getLevel(), radio.getBlockPos()), "Unsupported " + kind);
        return radio;
    }

    private static void publish(GameTestHelper h, String channel, Object value) {
        RbmkRtty.broadcast(h.getLevel(), channel, value);
        RbmkRtty.publish(h.getLevel());
    }

    private static String read(GameTestHelper h, String channel) {
        RbmkRtty.publish(h.getLevel());
        return RbmkRtty.listen(h.getLevel(), channel).signal.toString();
    }

    @GameTest(template = "empty")
    public static void signalRegistrationAndCrafting(GameTestHelper h) {
        for (Kind kind : Kind.values()) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, kind.id);
            Block block = ForgeRegistries.BLOCKS.getValue(id);
            h.assertTrue(block == kind.block.get() && block.asItem() == kind.item.get() && kind.type.get().isValid(block.defaultBlockState()), kind.id);
            h.assertTrue(block.getExplosionResistance() == 10F && block.defaultBlockState().getDestroySpeed(h.getLevel(), POS) == 0.1F, "Strength");
            ItemStack output = h.getLevel().getRecipeManager().byKey(id).orElseThrow().getResultItem(h.getLevel().registryAccess());
            h.assertTrue(output.is(kind.item.get()) && output.getCount() == 4, "Craft " + kind.id);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radioSenderMapsSupportAndComparator(GameTestHelper h) {
        RadioEntity s = place(h, Kind.SENDER, Blocks.REDSTONE_BLOCK);
        s.channel = "signals.tx";
        s.mode = true;
        s.mapping[15] = "high";
        s.tick();
        h.assertTrue("high".equals(read(h, s.channel)) && s.signal == 15, "Powered support");
        h.setBlock(POS.below(), Blocks.BARREL);
        ((Container) h.getBlockEntity(POS.below())).setItem(0, new ItemStack(Items.COAL));
        s.mapping[1] = "one";
        s.tick();
        h.assertTrue("one".equals(read(h, s.channel)), "Comparator override");
        s.mode = false;
        s.tick();
        h.assertTrue("one".equals(read(h, s.channel)), "Unchanged input");
        s.polling = true;
        s.tick();
        h.assertTrue("1".equals(read(h, s.channel)), "Polling passthrough");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void receiverWeakPowerOnEveryFace(GameTestHelper h) {
        RadioEntity r = place(h, Kind.RECEIVER, Blocks.STONE);
        r.channel = "signals.rx";
        for (int i = 0; i <= 15; i++) {
            publish(h, r.channel, i);
            r.tick();
            for (Direction side : Direction.values()) {
                h.assertTrue(h.getLevel().getSignal(r.getBlockPos(), side) == i, "Power " + i + " " + side);
            }
        }
        h.assertTrue(r.decode("-1") == 0 && r.decode("16") == 15 && r.decode("7.0") == 0, "Strict integer clamp");
        r.mode = true;
        r.mapping[13] = r.mapping[2] = "same";
        h.assertTrue(r.decode("same") == 13 && r.decode("different") == 0, "Highest duplicate wins");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void queuedPingAndPollingTimeout(GameTestHelper h) {
        RadioEntity r = place(h, Kind.RECEIVER, Blocks.STONE);
        r.channel = "signals.ping";
        r.polling = true;
        r.mode = true;
        r.mapping[5] = "ping";
        r.mapping[9] = "pong";
        publish(h, r.channel, "ping");
        r.tick();
        h.assertTrue(r.signal == 5 && "ping".equals(RbmkRtty.listen(h.getLevel(), r.channel).signal), "Reply waits for publication");
        RbmkRtty.publish(h.getLevel());
        r.tick();
        h.assertTrue(r.signal == 9, "Published reply");
        RbmkRtty.listen(h.getLevel(), r.channel).timeStamp--;
        r.tick();
        h.assertTrue(r.signal == 9, "One tick is still fresh");
        RbmkRtty.listen(h.getLevel(), r.channel).timeStamp--;
        r.tick();
        h.assertTrue(r.signal == 0, "Two ticks is stale");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void logicConditionsAndPriority(GameTestHelper h) {
        RadioEntity r = place(h, Kind.LOGIC, Blocks.STONE);
        String[] cases = {"4", "5", "6", "a5"};
        String[] truth = {"1000", "1100", "0110", "0010", "0100", "1010", "0100", "1011", "0101", "1010"};
        r.mapping[2] = "5";
        for (int op = 0; op < 10; op++) {
            r.conditions[2] = op;
            for (int i = 0; i < cases.length; i++) h.assertTrue(r.matches(cases[i], 2) == (truth[op].charAt(i) == '1'), "op " + op + " input " + cases[i]);
        }
        r.mapping[14] = "8";
        r.conditions[2] = 0;
        r.channel = "signals.logic";
        publish(h, r.channel, "3");
        r.tick();
        h.assertTrue(r.signal == 2, "Ascending");
        r.mode = true;
        r.tick();
        h.assertTrue(r.signal == 14, "Descending");
        r.polling = true;
        RbmkRtty.listen(h.getLevel(), r.channel).timeStamp -= 2;
        r.mapping[15] = "1";
        r.tick();
        h.assertTrue(r.signal == 15, "Stale input evaluated as zero");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void counterThreeFullTotalsAndZero(GameTestHelper h) {
        RadioEntity r = place(h, Kind.COUNTER, Blocks.BARREL);
        Container inv = (Container) h.getBlockEntity(POS.below());
        inv.setItem(0, new ItemStack(Items.COAL, 64));
        inv.setItem(1, new ItemStack(Items.COAL, 12));
        inv.setItem(2, new ItemStack(Items.IRON_INGOT, 15));
        for (int i = 0; i < 3; i++) r.channels[i] = "signals.count" + i;
        r.filter(0, new ItemStack(Items.COAL), false);
        r.filter(1, new ItemStack(Items.IRON_INGOT), false);
        r.filter(2, new ItemStack(Items.APPLE), false);
        r.tick();
        h.assertTrue(read(h, r.channels[0]).equals("76") && read(h, r.channels[1]).equals("15") && read(h, r.channels[2]).equals("0"), "Three totals");
        inv.clearContent();
        r.tick();
        h.assertTrue(read(h, r.channels[0]).equals("0"), "Return to zero");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void relaySubstitutionAndArithmetic(GameTestHelper h) {
        RadioEntity r = place(h, Kind.RELAY, Blocks.STONE);
        CompoundTag edit = new CompoundTag();
        edit.putString("c", "signals.out");
        edit.putString("e", "$signals.a$+2*$signals.b$+$missing$");
        r.configure(edit);
        publish(h, "signals.a", "3");
        publish(h, "signals.b", "4");
        r.tick();
        h.assertTrue(read(h, r.channel).equals("11.0"), "Precedence and missing variable");
        edit.putBoolean("m", true);
        edit.putString("e", "write!$signals.b$:$signals.a$");
        r.configure(edit);
        r.tick();
        h.assertTrue(read(h, r.channel).equals("write!4:3"), "Concatenation");
        edit.putBoolean("m", false);
        edit.putString("e", "$signals.a$+");
        r.configure(edit);
        r.tick();
        h.assertTrue(read(h, r.channel).equals("0"), "Invalid expression");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void readerEightChannelsAndForce(GameTestHelper h) {
        RadioEntity r = place(h, Kind.READER, RbmkRegistration.RBMK_CONTROL.get());
        RbmkControlManualEntity rods = (RbmkControlManualEntity) h.getBlockEntity(POS.below());
        rods.level = 0.679;
        for (int i = 0; i < 8; i++) {
            r.channels[i] = "signals.read" + i;
            r.names[i] = "EXTRACTION";
        }
        r.tick();
        for (String c : r.channels) h.assertTrue(read(h, c).equals("67"), "Extraction " + c);
        publish(h, r.channels[7], "marker");
        r.tick();
        h.assertTrue(read(h, r.channels[7]).equals("marker"), "Edge mode");
        r.polling = true;
        r.tick();
        h.assertTrue(read(h, r.channels[7]).equals("67"), "Poll");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void controllerPreservesBurstAcrossReload(GameTestHelper h) {
        RadioEntity r = place(h, Kind.CONTROLLER, RbmkRegistration.RBMK_CONTROL.get());
        RbmkControlManualEntity rods = (RbmkControlManualEntity) h.getBlockEntity(POS.below());
        h.assertTrue(r.polling, "Controller defaults to polling");
        r.polling = false;
        r.channel = "signals.control";
        publish(h, r.channel, "SetRods!25");
        r.tick();
        publish(h, r.channel, "extendrods!25");
        r.tick();
        r.load(r.saveWithoutMetadata());
        r.control(null);
        r.tick();
        h.assertTrue(rods.targetLevel == 0.5, "Reload must preserve active burst");
        r.control(null);
        r.tick();
        h.assertTrue(rods.targetLevel == 0.75, "New burst");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void originalRadioTagsRoundTrip(GameTestHelper h) {
        for (Kind kind : Kind.values()) {
            RadioEntity r = new RadioEntity(POS, kind.block.get().defaultBlockState());
            r.channel = "net";
            r.mapping[15] = "on";
            r.mode = true;
            r.signal = 13;
            r.updated = 9876543210L;
            r.prev = "text";
            r.channels[2] = "items";
            r.names[7] = "extraction";
            r.previous[7] = "42";
            r.counts[2] = 128;
            r.filter(2, new ItemStack(Items.APPLE), false);
            r.variables.putString("a", "1");
            r.expression = "$a$";
            if (kind == Kind.LOGIC) r.conditions[15] = 9;
            CompoundTag t = r.saveWithoutMetadata();
            h.assertTrue(switch (kind) {
                case LOGIC -> t.getBoolean("d") && t.getInt("c15") == 9;
                case SENDER, RECEIVER -> t.getString("m15").equals("on") && t.getLong("u") == 9876543210L && t.getInt("l") == 13;
                case READER -> t.getString("p7").equals("42") && t.getString("n7").equals("extraction");
                case CONTROLLER -> t.getString("prev").equals("text") && t.contains("r");
                case COUNTER -> t.getInt("l2") == 128 && t.getString("c2").equals("items") && t.contains("items");
                case RELAY -> t.getCompound("v").getString("a").equals("1") && t.getString("e").equals("$a$");
            }, "Original keys " + kind);
            RadioEntity copy = new RadioEntity(POS, r.getBlockState());
            copy.load(t);
            h.assertTrue(copy.saveWithoutMetadata().equals(t), "Round trip " + kind);
        }
        h.succeed();
    }
}
