package com.hbm.port.rtty;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.ROR;
import com.hbm.port.api.rtty.RORFunctionException;
import com.hbm.port.api.rtty.RTTYCardEnvironment;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.api.rtty.RTTYSubscription;
import com.hbm.port.block.ducts.DuctEntity;
import com.hbm.port.block.ducts.DuctsRegistration;
import com.hbm.port.block.fluidvalves.FluidCounterValveEntity;
import com.hbm.port.block.fluidvalves.FluidValvesRegistration;
import com.hbm.port.block.legacy3.Legacy3Registration;
import com.hbm.port.block.legacy3.SatLinkEntity;
import com.hbm.port.block.legacy3.TrackingRadarEntity;
import com.hbm.port.block.radio.RadioAutocalEntity;
import com.hbm.port.block.radio.RadioRegistration;
import com.hbm.port.block.radio.RadioTelexEntity;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.block.signals.RadioEntity;
import com.hbm.port.block.signals.SignalsRegistration;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.item.rtty.RttyCardItem;
import com.hbm.port.item.rtty.RttyRegistration;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import com.hbm.port.machine.keyforgemisc.MicrowaveEntity;
import com.hbm.port.machine.rbmk.RbmkRtty;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteControl;
import com.hbm.port.machine.satellite.SatelliteRelay;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import com.hbm.port.machine.turret.Turret2Registration;
import com.hbm.port.machine.turret.TurretArtyEntity;
import com.hbm.port.machine.turret.TurretEntity;
import com.hbm.port.machine.turret.TurretHimarsEntity;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Game tests for the RTTY slice (batch rtty1): bus semantics, subscriptions/NBT, the RTTY card
 * item and environment, AUTOCAL/TELEX/radio-torch CC-style callbacks, satellite relay delivery,
 * legacy3 sat-link/radar RTTY, fluid counter valve/duct gauge ROR, turret ROR, microwave callbacks
 * and the documented OpenComputers boundary.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RttyGameTests {
    private static final String TEMPLATE = "empty";
    private static final BlockPos REL = new BlockPos(1, 1, 1);
    private static final String CARD_SHA256 = "aeaFA725826419e7b3667b5286f5f8959563324d763221b0aacd961b62d8f8e8".toLowerCase();

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) h.fail(message);
    }

    private static Path root() {
        return Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    }

    private static BlockEntity place(GameTestHelper h, Block block) {
        h.setBlock(REL, block);
        return h.getLevel().getBlockEntity(h.absolutePos(REL));
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void rttyCardItemAssetsAndOcRecipeBoundary(GameTestHelper h) throws Exception {
        check(h, RttyRegistration.RTTY_CARD.get() instanceof RttyCardItem, "rtty_card is not an RttyCardItem");
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "rtty_card");
        check(h, ForgeRegistries.ITEMS.getKey(RttyRegistration.RTTY_CARD.get()).equals(id), "rtty_card registry id");
        check(h, ForgeRegistries.ITEMS.getValue(id) == RttyRegistration.RTTY_CARD.get(), "rtty_card registry lookup");
        ItemStack stack = new ItemStack(RttyRegistration.RTTY_CARD.get());
        check(h, stack.getMaxStackSize() == 1, "rtty_card must stack to 1");
        check(h, RttyCardItem.TIER == 1, "original Driver.TIER_2 constant is 1");
        check(h, stack.getDescriptionId().equals("item.hbm.rtty_card"), "rtty_card description id " + stack.getDescriptionId());

        List<Component> plain = new ArrayList<>();
        stack.getItem().appendHoverText(stack, h.getLevel(), plain, TooltipFlag.Default.NORMAL);
        check(h, plain.size() == 2, "plain rtty_card tooltip line count " + plain.size());
        check(h, plain.get(0).getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("item.hbm.rtty_card.desc"), "rtty_card desc key");
        check(h, plain.get(1).getString().equals("Tier 2"), "rtty_card tier line " + plain.get(1).getString());
        CompoundTag tag = new CompoundTag();
        CompoundTag node = new CompoundTag();
        node.putString("address", "a1b2c3");
        CompoundTag data = new CompoundTag();
        data.put("node", node);
        tag.put("oc:data", data);
        stack.setTag(tag);
        check(h, "a1b2c3".equals(RttyCardItem.address(stack)), "card address NBT read");
        List<Component> withAddress = new ArrayList<>();
        stack.getItem().appendHoverText(stack, h.getLevel(), withAddress, TooltipFlag.Default.NORMAL);
        check(h, withAddress.size() == 3 && withAddress.get(1).getString().equals("a1b2c3"), "rtty_card address tooltip");
        check(h, new RTTYCardEnvironment(h.getLevel(), "addr").address().equals("addr"), "environment address");

        check(h, h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm", "soldering/rtty_card")).isEmpty(),
                "rtty_card soldering recipe must stay absent without OpenComputers items");
        check(h, !Files.exists(root().resolve("src/main/resources/data/hbm/recipes/rtty_card.json")), "no invented vanilla recipe");

        byte[] png;
        try (InputStream in = RttyGameTests.class.getResourceAsStream("/assets/hbm/textures/item/rtty_card.png")) {
            check(h, in != null, "rtty_card texture missing from resources");
            png = in.readAllBytes();
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest(png)) hex.append(String.format("%02x", b));
        check(h, hex.toString().equals(CARD_SHA256), "rtty_card texture is not the byte-identical original");
        try (InputStream in = RttyGameTests.class.getResourceAsStream("/assets/hbm/models/item/rtty_card.json")) {
            check(h, in != null, "rtty_card item model missing");
            String model = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            check(h, model.contains("hbm:item/rtty_card"), "rtty_card model texture reference");
        }
        for (String code : List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn")) {
            Path lang = root().resolve("merge/rtty1/lang_" + code + ".json");
            check(h, Files.exists(lang), "missing lang fragment " + code);
            String text = Files.readString(lang, StandardCharsets.UTF_8);
            check(h, text.contains("\"item.hbm.rtty_card\"") && text.contains("\"item.hbm.rtty_card.desc\""),
                    "lang fragment keys " + code);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void busQueuesAggregatesPingsAndTestChannel(GameTestHelper h) {
        Level level = h.getLevel();
        RTTYSystem.broadcast(level, "rtty.bus.agg", "5");
        check(h, RTTYSystem.peek(level, "rtty.bus.agg") == null, "queued signal visible before publish");
        RTTYSystem.broadcast(level, "rtty.bus.agg", 7);
        RTTYSystem.broadcast(level, "rtty.bus.frac", "1.5");
        RTTYSystem.broadcast(level, "rtty.bus.frac", "2.5");
        RTTYSystem.publish(level);
        RTTYSystem.RTTYChannel agg = RTTYSystem.peek(level, "rtty.bus.agg");
        check(h, agg != null && "12".equals(agg.signal) && agg.timeStamp == level.getGameTime(), "integer aggregation/timestamp");
        RTTYSystem.RTTYChannel frac = RTTYSystem.peek(level, "rtty.bus.frac");
        check(h, frac != null && "2.5".equals(frac.signal), "fractional values are not summed");
        check(h, RTTYSystem.peek(level, "rtty.bus.missing") == null, "missing channel must be null");
        RTTYSystem.RTTYChannel test = RTTYSystem.peek(level, RTTYSystem.TEST_CHANNEL);
        check(h, test != null && String.valueOf(RTTYSystem.getTestSender(level.getGameTime())).equals(String.valueOf(test.signal)),
                "test channel melody");
        check(h, "4:6:0".equals(RTTYSystem.getTestSender(0)), "Song of Storms first beat");

        RTTYSystem.broadcast(level, "rtty.bus.ping", "ping");
        RTTYSystem.publish(level);
        RTTYSystem.RTTYChannel pinged = RTTYSystem.listen(level, "rtty.bus.ping");
        check(h, pinged != null && "ping".equals(pinged.signal), "listen returns channel and queues pong");
        RTTYSystem.publish(level);
        check(h, "pong".equals(RTTYSystem.peek(level, "rtty.bus.ping").signal), "fresh ping replied with pong");

        boolean previousPing = HbmConfig.ROR_ALLOW_PING.get();
        try {
            HbmConfig.ROR_ALLOW_PING.set(false);
            RTTYSystem.broadcast(level, "rtty.bus.ping2", "ping");
            RTTYSystem.publish(level);
            RTTYSystem.listen(level, "rtty.bus.ping2");
            RTTYSystem.publish(level);
            check(h, "ping".equals(RTTYSystem.peek(level, "rtty.bus.ping2").signal), "ROR_ALLOW_PING=false suppressed pong");
        } finally {
            HbmConfig.ROR_ALLOW_PING.set(previousPing);
        }

        RTTYSystem.broadcast(level, "rtty.bus.facade", "through");
        RbmkRtty.publish(level);
        check(h, RbmkRtty.listen(level, "rtty.bus.facade") == RTTYSystem.peek(level, "rtty.bus.facade"),
                "RbmkRtty facade shares the API channel objects");
        RbmkRtty.broadcast(level, "rtty.bus.facade2", "back");
        RTTYSystem.publish(level);
        check(h, "back".equals(RTTYSystem.peek(level, "rtty.bus.facade2").signal), "RbmkRtty broadcasts reach RTTYSystem");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void subscriptionsOrderingUnsubscribeAndNbtSnapshot(GameTestHelper h) {
        Level level = h.getLevel();
        List<String> events = new ArrayList<>();
        RTTYSubscription first = RTTYSystem.subscribe(level, "rtty.sub.a", (l, c, m) -> events.add("first:" + c + ":" + m.signal));
        RTTYSubscription second = RTTYSystem.subscribe(level, "rtty.sub.a", (l, c, m) -> events.add("second:" + c + ":" + m.signal));
        RTTYSubscription other = RTTYSystem.subscribe(level, "rtty.sub.b", (l, c, m) -> events.add("other:" + c + ":" + m.signal));
        try {
            check(h, RTTYSystem.subscriberCount(level, "rtty.sub.a") == 2, "subscriber count");
            RTTYSystem.broadcast(level, "rtty.sub.a", "1");
            RTTYSystem.broadcast(level, "rtty.sub.b", "b");
            RTTYSystem.broadcast(level, "rtty.sub.a", "2");
            RTTYSystem.broadcast(level, "rtty.sub.c", "c");
            RTTYSystem.publish(level);
            check(h, events.equals(List.of("first:rtty.sub.a:3", "second:rtty.sub.a:3", "other:rtty.sub.b:b")),
                    "publish ordering/subscription order " + events);
            check(h, RTTYSystem.unsubscribe(second) && !RTTYSystem.unsubscribe(second), "unsubscribe idempotence");
            check(h, RTTYSystem.subscriberCount(level, "rtty.sub.a") == 1, "count after unsubscribe");
            events.clear();
            RTTYSystem.broadcast(level, "rtty.sub.a", "next");
            RTTYSystem.publish(level);
            check(h, events.equals(List.of("first:rtty.sub.a:next")), "unsubscribed listener not called " + events);
            first.close();
            check(h, RTTYSystem.subscriberCount(level, "rtty.sub.a") == 0 && !first.active(), "close detaches subscription");
        } finally {
            first.unsubscribe();
            second.unsubscribe();
            other.unsubscribe();
        }

        CompoundTag snapshot = RTTYSystem.saveToNbt(level, new CompoundTag());
        try {
            RTTYSystem.broadcast(level, "rtty.nbt.str", "hello");
            RTTYSystem.broadcast(level, "rtty.nbt.int", 42);
            RTTYSystem.broadcast(level, "rtty.nbt.long", 1234567890123L);
            RTTYSystem.broadcast(level, "rtty.nbt.bool", true);
            RTTYSystem.broadcast(level, "rtty.nbt.char", 'x');
            RTTYSystem.publish(level);
            CompoundTag saved = RTTYSystem.saveToNbt(level, new CompoundTag());
            check(h, saved.getList("channels", Tag.TAG_COMPOUND).size() >= 5, "NBT channels list");
            RTTYSystem.loadFromNbt(level, new CompoundTag());
            check(h, RTTYSystem.peek(level, "rtty.nbt.str") == null, "empty NBT clears channels");
            RTTYSystem.loadFromNbt(level, saved);
            check(h, "hello".equals(RTTYSystem.peek(level, "rtty.nbt.str").signal), "NBT string roundtrip");
            check(h, Integer.valueOf(42).equals(RTTYSystem.peek(level, "rtty.nbt.int").signal), "NBT int roundtrip");
            check(h, Long.valueOf(1234567890123L).equals(RTTYSystem.peek(level, "rtty.nbt.long").signal), "NBT long roundtrip");
            check(h, Boolean.TRUE.equals(RTTYSystem.peek(level, "rtty.nbt.bool").signal), "NBT boolean roundtrip");
            check(h, Character.valueOf('x').equals(RTTYSystem.peek(level, "rtty.nbt.char").signal), "NBT char roundtrip");
            long stamp = RTTYSystem.peek(level, "rtty.nbt.str").timeStamp;
            check(h, stamp == level.getGameTime(), "NBT timestamp roundtrip");
        } finally {
            RTTYSystem.loadFromNbt(level, snapshot);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void cardEnvironmentHandlesEventsAndNbt(GameTestHelper h) {
        Level level = h.getLevel();
        RTTYCardEnvironment env = new RTTYCardEnvironment(level, "card-1");
        List<String> emitted = new ArrayList<>();
        env.setSignalSink((channel, signal) -> emitted.add(channel + "=" + signal));
        check(h, "rtty".equals(env.componentName()) && List.of(env.methods()).equals(List.of("open", "bindEvent", "unbindEvent")),
                "card environment component metadata");
        RTTYCardEnvironment.Handle handle = env.open("rtty.card.chan");
        check(h, "rtty.card.chan".equals(handle.channel()), "handle channel");
        Object[] emptyRead = handle.read();
        check(h, emptyRead.length == 2 && emptyRead[0] == null && Boolean.FALSE.equals(emptyRead[1]), "unpublished handle read");
        handle.write("hello");
        RTTYSystem.publish(level);
        Object[] firstRead = handle.read();
        check(h, "hello".equals(firstRead[0]) && Boolean.TRUE.equals(firstRead[1]), "first handle read is new");
        Object[] secondRead = handle.read();
        check(h, "hello".equals(secondRead[0]) && Boolean.FALSE.equals(secondRead[1]), "repeat read is not new");
        try {
            env.bindEvent("rtty.card.evt");
            env.bindEvent("rtty.card.evt");
            check(h, env.boundEvents().size() == 1, "bind event dedup");
        } catch (RuntimeException ex) {
            check(h, false, "bind event failed " + ex);
        }
        RTTYSystem.broadcast(level, "rtty.card.evt", "first");
        RTTYSystem.publish(level);
        env.update();
        check(h, emitted.equals(List.of("rtty.card.evt=first")), "bound event emitted once " + emitted);
        env.update();
        check(h, emitted.size() == 1, "same timestamp not re-emitted");
        RTTYSystem.broadcast(level, "rtty.card.evt", "second");
        RTTYSystem.publish(level);
        /* Two publishes inside one test tick share the game time; emulate the next server tick. */
        RTTYSystem.peek(level, "rtty.card.evt").timeStamp += 1;
        env.update();
        check(h, emitted.equals(List.of("rtty.card.evt=first", "rtty.card.evt=second")), "next timestamp emitted " + emitted);
        env.unbindEvent("rtty.card.evt");
        RTTYSystem.broadcast(level, "rtty.card.evt", "third");
        RTTYSystem.publish(level);
        env.update();
        check(h, emitted.size() == 2, "unbound event stopped");

        env.bindEvent("rtty.card.evt");
        CompoundTag envTag = new CompoundTag();
        env.save(envTag);
        check(h, envTag.getList(RTTYCardEnvironment.NBT_BOUND_EVENTS, Tag.TAG_STRING).size() == 1
                && "rtty.card.evt".equals(envTag.getList("boundEvents", Tag.TAG_STRING).getString(0)), "boundEvents NBT key");
        RTTYCardEnvironment restored = new RTTYCardEnvironment(level, "card-2");
        restored.load(envTag);
        check(h, restored.boundEvents().containsKey("rtty.card.evt"), "boundEvents load");
        CompoundTag emptyTag = new CompoundTag();
        new RTTYCardEnvironment(level, "card-3").save(emptyTag);
        check(h, !emptyTag.contains("boundEvents"), "empty boundEvents not written");

        CompoundTag handleTag = new CompoundTag();
        handle.save(handleTag);
        check(h, "card-1".equals(handleTag.getString("cardAddress")) && "rtty.card.chan".equals(handleTag.getString("channel")),
                "handle NBT keys cardAddress/channel");
        RTTYCardEnvironment.Handle loaded = new RTTYCardEnvironment.Handle();
        loaded.load(handleTag);
        check(h, "card-1".equals(loaded.address()) && "rtty.card.chan".equals(loaded.channel()), "handle load");
        try {
            env.open("");
            check(h, false, "empty channel accepted");
        } catch (IllegalArgumentException ex) {
            check(h, "bad argument #1 (channel name expected, got no value)".equals(ex.getMessage()), "empty channel error text");
        }
        try {
            Object[] opened = env.invoke("open", new ComputerPeripheral.Arguments("rtty.card.chan2"));
            check(h, opened.length == 1 && opened[0] instanceof RTTYCardEnvironment.Handle, "peripheral open");
            Object[] written = ((RTTYCardEnvironment.Handle) opened[0]).invoke("writeSync",
                    new ComputerPeripheral.Arguments("sync"));
            check(h, written.length == 0, "writeSync return");
            RTTYSystem.publish(level);
            Object[] read = ((RTTYCardEnvironment.Handle) opened[0]).invoke("readSync", new ComputerPeripheral.Arguments());
            check(h, "sync".equals(read[0]) && Boolean.TRUE.equals(read[1]), "readSync sees published sync write");
            check(h, List.of(((RTTYCardEnvironment.Handle) opened[0]).methods()).contains("channel"), "handle methods");
        } catch (Exception ex) {
            check(h, false, "peripheral invoke failed: " + ex);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void autocalComputerPeripheralCallbacks(GameTestHelper h) {
        BlockEntity be = place(h, RadioRegistration.AUTOCAL.get());
        check(h, be instanceof RadioAutocalEntity, "autocal block entity");
        RadioAutocalEntity autocal = (RadioAutocalEntity) be;
        try {
            check(h, "radio_autocal".equals(autocal.componentName()), "autocal component name");
            check(h, List.of(autocal.methods()).equals(List.of("setBuffer", "getBuffer", "setScript", "getScript",
                    "setState", "getState", "setIgnoreError", "getIgnoreError", "setAutoReboot", "getAutoReboot", "getHistory")),
                    "autocal method list");
            autocal.invoke("setScript", new ComputerPeripheral.Arguments(" buffer 5 \n send chan \n"));
            check(h, autocal.script.length == 2 && "buffer 5".equals(autocal.script[0]) && "send chan".equals(autocal.script[1]),
                    "setScript splits/trims lines");
            check(h, "buffer 5\nsend chan\n".equals(autocal.invoke("getScript", new ComputerPeripheral.Arguments())[0]),
                    "getScript trailing newline");
            Object[] ok = autocal.invoke("setBuffer", new ComputerPeripheral.Arguments("abcdef"));
            check(h, Boolean.TRUE.equals(ok[0]) && "abcdef".equals(autocal.invoke("getBuffer", new ComputerPeripheral.Arguments())[0]),
                    "setBuffer/getBuffer");
            Object[] truncated = autocal.invoke("setBuffer", new ComputerPeripheral.Arguments("x".repeat(300)));
            check(h, Boolean.FALSE.equals(truncated[0])
                    && ((String) autocal.invoke("getBuffer", new ComputerPeripheral.Arguments())[0]).length() == 256,
                    "setBuffer truncation returns false and caps at 256");

            autocal.invoke("setState", new ComputerPeripheral.Arguments(true));
            check(h, Boolean.TRUE.equals(autocal.invoke("getState", new ComputerPeripheral.Arguments())[0]) && autocal.isOn,
                    "setState true");
            autocal.invoke("setScript", new ComputerPeripheral.Arguments("nop"));
            check(h, !autocal.isOn && "Script has changed".equals(autocal.history[5]), "setScript while on stops");
            autocal.invoke("setState", new ComputerPeripheral.Arguments(false));
            check(h, !autocal.isOn && "User requested shutdown".equals(autocal.history[5])
                    && "".equals(autocal.invoke("getBuffer", new ComputerPeripheral.Arguments())[0]),
                    "setState false stops and clears buffer");
            autocal.invoke("setState", new ComputerPeripheral.Arguments(false));
            check(h, "User requested shutdown".equals(autocal.history[5]), "setState false while off still stops with original reason");
            autocal.invoke("setIgnoreError", new ComputerPeripheral.Arguments(true));
            check(h, Boolean.TRUE.equals(autocal.invoke("getIgnoreError", new ComputerPeripheral.Arguments())[0]) && autocal.ignoreError,
                    "ignore error callbacks");
            autocal.invoke("setAutoReboot", new ComputerPeripheral.Arguments(true));
            check(h, Boolean.TRUE.equals(autocal.invoke("getAutoReboot", new ComputerPeripheral.Arguments())[0]) && autocal.autoReboot,
                    "auto reboot callbacks");
            Object[] history0 = autocal.invoke("getHistory", new ComputerPeripheral.Arguments(0));
            Object[] history6 = autocal.invoke("getHistory", new ComputerPeripheral.Arguments(6));
            Object[] historyNeg = autocal.invoke("getHistory", new ComputerPeripheral.Arguments(-1));
            check(h, history0.length == 1 && history0[0] instanceof String && history6.length == 0 && historyNeg.length == 0,
                    "getHistory bounds");
            try {
                autocal.invoke("noSuchMethod", new ComputerPeripheral.Arguments());
                check(h, false, "unknown peripheral method accepted");
            } catch (NoSuchMethodException expected) { }
        } catch (Exception ex) {
            check(h, false, "autocal callback threw " + ex);
        } finally {
            h.getLevel().removeBlock(h.absolutePos(REL), false);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void telexComputerPeripheralCallbacks(GameTestHelper h) {
        BlockEntity be = place(h, RadioRegistration.TELEX.get());
        check(h, be instanceof RadioTelexEntity, "telex block entity");
        RadioTelexEntity telex = (RadioTelexEntity) be;
        List<net.minecraft.world.entity.item.ItemEntity> drops = new ArrayList<>();
        try {
            check(h, "ntm_telex".equals(telex.componentName()), "telex component name");
            check(h, List.of(telex.methods()).equals(List.of("getChannels", "setChannels", "getSendingTexts",
                    "getReceivingText", "setSendingText", "printMessage", "clearAll", "sendMessage")), "telex method list");
            check(h, java.util.Arrays.equals(telex.invoke("getChannels", new ComputerPeripheral.Arguments()), new Object[]{"", ""}),
                    "initial channels");
            Object[] old = telex.invoke("setChannels", new ComputerPeripheral.Arguments("rx1", "tx1"));
            check(h, java.util.Arrays.equals(old, new Object[]{"", ""}), "setChannels returns old tx/rx");
            check(h, java.util.Arrays.equals(telex.invoke("getChannels", new ComputerPeripheral.Arguments()), new Object[]{"tx1", "rx1"}),
                    "setChannels order rx, tx");
            String longLine = "L".repeat(40);
            Object[] set = telex.invoke("setSendingText", new ComputerPeripheral.Arguments("line0", "line1", "", longLine));
            check(h, Boolean.TRUE.equals(set[0]), "setSendingText return");
            Object[] texts = telex.invoke("getSendingTexts", new ComputerPeripheral.Arguments());
            check(h, texts.length == 5 && "line0".equals(texts[0]) && "line1".equals(texts[1]) && "".equals(texts[2])
                    && ("L".repeat(33)).equals(texts[3]) && "".equals(texts[4]), "setSendingText clear/truncate/missing arg");
            check(h, Boolean.TRUE.equals(telex.invoke("sendMessage", new ComputerPeripheral.Arguments())[0]) && telex.isSending,
                    "sendMessage starts sending");
            check(h, Boolean.FALSE.equals(telex.invoke("sendMessage", new ComputerPeripheral.Arguments())[0]),
                    "sendMessage rejects while sending");
            telex.rxBuffer[0] = "alpha";
            telex.rxBuffer[1] = "beta";
            telex.writingLine = 2;
            Object[] receiving = telex.invoke("getReceivingText", new ComputerPeripheral.Arguments());
            check(h, "alpha".equals(receiving[0]) && "beta".equals(receiving[1]), "getReceivingText");
            telex.invoke("clearAll", new ComputerPeripheral.Arguments());
            check(h, "".equals(telex.rxBuffer[0]) && "".equals(telex.rxBuffer[1]) && telex.writingLine == 0, "clearAll");
            telex.rxBuffer[0] = "print0";
            telex.rxBuffer[1] = "print1";
            telex.invoke("printMessage", new ComputerPeripheral.Arguments());
            AABB box = new AABB(h.absolutePos(REL)).inflate(2.0D);
            drops.addAll(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box,
                    e -> e.getItem().is(Items.PAPER)));
            check(h, drops.size() == 1, "printMessage spawned one paper");
            ItemStack paper = drops.get(0).getItem();
            check(h, "Message".equals(paper.getHoverName().getString()), "printed paper name");
            CompoundTag display = paper.getOrCreateTag().getCompound("display");
            check(h, display.getList("Lore", Tag.TAG_STRING).size() == 2
                    && "\u00a7r\u00a77print0".equals(display.getList("Lore", Tag.TAG_STRING).getString(0)),
                    "printed paper lore");
            try {
                telex.invoke("bogus", new ComputerPeripheral.Arguments());
                check(h, false, "unknown telex method accepted");
            } catch (NoSuchMethodException expected) { }
        } catch (Exception ex) {
            check(h, false, "telex callback threw " + ex);
        } finally {
            for (net.minecraft.world.entity.item.ItemEntity drop : drops) drop.discard();
            h.getLevel().removeBlock(h.absolutePos(REL), false);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void radioTorchComputerPeripherals(GameTestHelper h) {
        Level level = h.getLevel();
        h.setBlock(REL, Blocks.STONE);
        h.setBlock(REL.east(), Blocks.STONE);
        h.setBlock(REL.west(), Blocks.STONE);
        h.setBlock(REL.north(), Blocks.STONE);
        h.setBlock(REL.above(), SignalsRegistration.Kind.SENDER.block.get());
        RadioEntity sender = (RadioEntity) level.getBlockEntity(h.absolutePos(REL.above()));
        h.setBlock(REL.east().above(), SignalsRegistration.Kind.CONTROLLER.block.get());
        RadioEntity controller = (RadioEntity) level.getBlockEntity(h.absolutePos(REL.east().above()));
        h.setBlock(REL.west().above(), SignalsRegistration.Kind.READER.block.get());
        RadioEntity reader = (RadioEntity) level.getBlockEntity(h.absolutePos(REL.west().above()));
        h.setBlock(REL.north().above(), SignalsRegistration.Kind.LOGIC.block.get());
        RadioEntity logic = (RadioEntity) level.getBlockEntity(h.absolutePos(REL.north().above()));
        check(h, sender != null && controller != null && reader != null && logic != null, "torch entities placed on support");
        try {
            check(h, "radio_torch".equals(sender.componentName()) && sender.methods().length == 8, "sender component");
            sender.invoke("setChannel", new ComputerPeripheral.Arguments("torch.ch"));
            check(h, "torch.ch".equals(sender.invoke("getChannel", new ComputerPeripheral.Arguments())[0]), "sender getChannel");
            sender.invoke("setPolling", new ComputerPeripheral.Arguments(true));
            check(h, Boolean.TRUE.equals(sender.invoke("getPolling", new ComputerPeripheral.Arguments())[0]), "sender polling");
            sender.invoke("setCustomMap", new ComputerPeripheral.Arguments(true));
            check(h, Boolean.TRUE.equals(sender.invoke("getCustomMap", new ComputerPeripheral.Arguments())[0]), "sender custom map");
            sender.invoke("setCustomMapValues", new ComputerPeripheral.Arguments(Map.of(1, "one", 2, "two")));
            String[] mapping = (String[]) sender.invoke("getCustomMapValues", new ComputerPeripheral.Arguments())[0];
            check(h, "one".equals(mapping[0]) && "two".equals(mapping[1]) && "".equals(mapping[2]), "custom mapping table");

            check(h, "radio_controller".equals(controller.componentName()) && controller.methods().length == 5, "controller component");
            controller.invoke("setChannel", new ComputerPeripheral.Arguments("ctrl.ch"));
            controller.invoke("send", new ComputerPeripheral.Arguments("command"));
            RTTYSystem.publish(level);
            RTTYSystem.RTTYChannel sent = RTTYSystem.peek(level, "ctrl.ch");
            check(h, sent != null && "command".equals(sent.signal), "controller send queues RTTY signal");
            controller.invoke("setPolling", new ComputerPeripheral.Arguments(false));
            check(h, Boolean.FALSE.equals(controller.invoke("getPolling", new ComputerPeripheral.Arguments())[0]), "controller polling");

            check(h, "radio_reader".equals(reader.componentName()) && reader.methods().length == 7, "reader component");
            reader.invoke("setChannel", new ComputerPeripheral.Arguments(0, "reader.ch"));
            check(h, "reader.ch".equals(reader.invoke("getChannel", new ComputerPeripheral.Arguments(0))[0]), "reader channel");
            reader.invoke("setName", new ComputerPeripheral.Arguments(0, "value"));
            check(h, "value".equals(reader.invoke("getName", new ComputerPeripheral.Arguments(0))[0]), "reader name");
            check(h, "".equals(reader.invoke("read", new ComputerPeripheral.Arguments(0))[0]), "reader last value");
            check(h, reader.invoke("getChannel", new ComputerPeripheral.Arguments(8)).length == 0, "reader index bounds");
            check(h, reader.invoke("read", new ComputerPeripheral.Arguments(-1)).length == 0, "reader negative index");

            check(h, logic.componentName() == null && logic.methods().length == 0, "logic torch has no OC component");
            try {
                logic.invoke("getChannel", new ComputerPeripheral.Arguments());
                check(h, false, "logic torch accepted peripheral method");
            } catch (NoSuchMethodException expected) { }
        } catch (Exception ex) {
            check(h, false, "torch peripheral threw " + ex);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void satelliteRelayDeliversRttysAndOrbitAnnounces(GameTestHelper h) {
        Level level = h.getLevel();
        SatelliteRelay relay = new SatelliteRelay();
        relay.onOrbit(level, 12.8D, 64D, -3.2D);
        check(h, relay.targetX == 12 && relay.targetZ == -4, "onOrbit floors target coordinates");
        RTTYSystem.publish(level);
        RTTYSystem.RTTYChannel link = RTTYSystem.peek(level, SatelliteBase.CHAN_SATLINK);
        check(h, link != null && "Established connection to DIMENSIONAL_RELAY at 12 / -4".equals(link.signal),
                "onOrbit SAT_LINK broadcast " + (link == null ? "null" : link.signal));
        SatelliteControl.command(level, relay, SatelliteRelay.CMD_RELAY, "0", "rtty.sat.relay", "hello", "world");
        Level target = RTTYSystem.worldByDimensionId(level.getServer(), 0);
        check(h, target != null, "overworld dimension mapping");
        RTTYSystem.publish(target);
        RTTYSystem.RTTYChannel delivered = RTTYSystem.peek(target, "rtty.sat.relay");
        check(h, delivered != null && "hello world".equals(delivered.signal), "relay message delivered to target dimension");
        relay.onCommand(level, SatelliteRelay.CMD_RELAY, "999", "rtty.sat.nodim", "ignored");
        RTTYSystem.publish(level);
        check(h, RTTYSystem.peek(level, "rtty.sat.nodim") == null, "unmapped dimension is a no-op");
        relay.onCommand(level, SatelliteRelay.CMD_RELAY, "0", "rtty.sat.short");
        RTTYSystem.publish(level);
        check(h, RTTYSystem.peek(level, "rtty.sat.short") == null, "relay needs a message word");
        boolean threw = false;
        try {
            relay.onCommand(level, SatelliteRelay.CMD_RELAY, "notanumber", "rtty.sat.bad", "x");
        } catch (RORFunctionException ex) {
            threw = true;
        }
        check(h, threw, "malformed dimension must throw the original ROR format exception");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void legacy3SatLinkAndRadarBroadcastThroughRttys(GameTestHelper h) throws Exception {
        Level level = h.getLevel();
        SatLinkEntity link = new SatLinkEntity(h.absolutePos(REL), Legacy3Registration.MACHINE_SATLINK.get().defaultBlockState());
        link.setLevel(level);
        SatelliteRelay satellite = new SatelliteRelay();
        int freq = 918273;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        data.put(freq, satellite);
        try {
            link.freq = freq;
            link.runRORFunction("FUN:txrx", new String[]{"rtty.legacy.sat", "gettarget"});
            check(h, satellite.tx.equals("0;0"), "satellite gettarget reply " + satellite.tx);
            RTTYSystem.publish(level);
            RTTYSystem.RTTYChannel reply = RTTYSystem.peek(level, "rtty.legacy.sat");
            check(h, reply != null && "0;0".equals(reply.signal), "sat-link txrx reply is on the RTTY bus");

            link.invoke("setFreq", new ComputerPeripheral.Arguments(freq));
            check(h, link.freq == freq && Integer.valueOf(freq).equals(link.invoke("getFreq", new ComputerPeripheral.Arguments())[0]),
                    "sat-link OC setFreq/getFreq");
            link.invoke("send", new ComputerPeripheral.Arguments("settarget 7 9"));
            check(h, satellite.targetX == 7 && satellite.targetZ == 9, "sat-link OC send executes command");
            link.invoke("send", new ComputerPeripheral.Arguments("gettarget"));
            check(h, "7;9".equals(link.invoke("read", new ComputerPeripheral.Arguments())[0]), "sat-link OC read rx");
            check(h, "DIMENSIONAL_RELAY".equals(link.invoke("getType", new ComputerPeripheral.Arguments())[0]), "sat-link OC getType");

            TrackingRadarEntity radar = new TrackingRadarEntity(h.absolutePos(REL.west()),
                    Legacy3Registration.MACHINE_TRACKING_RADAR.get().defaultBlockState());
            radar.setLevel(level);
            radar.knownSats.add(new int[]{freq, 10, 20, 30});
            radar.runRORFunction("FUN:getdata", new String[]{"1", "rtty.legacy.radar"});
            RTTYSystem.publish(level);
            RTTYSystem.RTTYChannel radarOut = RTTYSystem.peek(level, "rtty.legacy.radar");
            check(h, radarOut != null && "10-20-30".equals(radarOut.signal), "tracking radar getdata broadcast");
        } finally {
            data.sats.remove(freq);
            data.setDirty();
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void fluidValveAndDuctGaugeRorAndPeripherals(GameTestHelper h) {
        BlockEntity valveBe = place(h, FluidValvesRegistration.FLUID_COUNTER_VALVE.get());
        check(h, valveBe instanceof FluidCounterValveEntity, "counter valve entity");
        FluidCounterValveEntity valve = (FluidCounterValveEntity) valveBe;
        check(h, RadioEndpoint.reader(valve) == valve && RadioEndpoint.controller(valve) == valve, "valve is a RoR endpoint");
        try {
            valve.setFluidType(HbmFluids.WATER);
            valve.runRORFunction("FUN:setstate", new String[]{"0"});
            check(h, "0".equals(valve.provideRORValue("VAL:state")) && valve.getState() == 0, "valve close via RoR");
            valve.runRORFunction("FUN:setstate", new String[]{"1"});
            check(h, "1".equals(valve.provideRORValue("VAL:state")) && valve.getState() == 1, "valve open via RoR");
            check(h, "0".equals(valve.provideRORValue("VAL:value")) && valve.provideRORValue("VAL:nope") == null, "valve value/default");
            valve.runRORFunction("FUN:reset", new String[0]);
            boolean threw = false;
            try {
                valve.runRORFunction("FUN:setstate", new String[]{"2"});
            } catch (RORFunctionException ex) {
                threw = true;
            }
            check(h, threw, "valve setstate out of range");
            check(h, "ntm_fluid_counter_valve".equals(valve.componentName()), "valve component name");
            check(h, "WATER".equals(valve.invoke("getFluid", new ComputerPeripheral.Arguments())[0]), "valve OC getFluid");
            check(h, Long.valueOf(0L).equals(valve.invoke("getCounter", new ComputerPeripheral.Arguments())[0]), "valve OC getCounter");
            valve.invoke("setState", new ComputerPeripheral.Arguments(0));
            check(h, Integer.valueOf(0).equals(valve.invoke("getState", new ComputerPeripheral.Arguments())[0]), "valve OC setState/getState");
            valve.invoke("resetCounter", new ComputerPeripheral.Arguments());
            try {
                valve.invoke("setState", new ComputerPeripheral.Arguments(2));
                check(h, false, "valve OC setState 2 accepted");
            } catch (IllegalArgumentException expected) { }
        } catch (Exception ex) {
            check(h, false, "valve peripheral threw " + ex);
        } finally {
            h.getLevel().removeBlock(h.absolutePos(REL), false);
        }

        BlockEntity ductBe = place(h, DuctsRegistration.GAUGE.get());
        check(h, ductBe instanceof DuctEntity, "gauge duct entity");
        DuctEntity duct = (DuctEntity) ductBe;
        duct.setFluidType(HbmFluids.WATER);
        duct.deltaTick = 123L;
        duct.deltaLastSecond = 456L;
        check(h, RadioEndpoint.reader(duct) == duct, "gauge duct is a RoR reader target");
        check(h, "123".equals(duct.provideRORValue("VAL:deltatick")) && "456".equals(duct.provideRORValue("VAL:deltasecond"))
                && duct.provideRORValue("VAL:nope") == null, "duct gauge RoR values");
        try {
            check(h, "ntm_fluid_gauge".equals(duct.componentName()), "duct gauge component name");
            Object[] transfer = duct.invoke("getTransfer", new ComputerPeripheral.Arguments());
            check(h, transfer.length == 2 && Long.valueOf(123L).equals(transfer[0]) && Long.valueOf(456L).equals(transfer[1]),
                    "duct gauge OC getTransfer");
            check(h, "WATER".equals(duct.invoke("getFluid", new ComputerPeripheral.Arguments())[0]), "duct gauge OC getFluid");
            Object[] info = duct.invoke("getInfo", new ComputerPeripheral.Arguments());
            check(h, info.length == 6 && "WATER".equals(info[2]) && Integer.valueOf(h.absolutePos(REL).getX()).equals(info[3]),
                    "duct gauge OC getInfo");
        } catch (Exception ex) {
            check(h, false, "duct gauge peripheral threw " + ex);
        }
        h.setBlock(REL.west(), DuctsRegistration.PAINT.get());
        DuctEntity plain = (DuctEntity) h.getLevel().getBlockEntity(h.absolutePos(REL.west()));
        check(h, plain.componentName() == null && plain.provideRORValue("VAL:deltatick") == null,
                "non-gauge duct must not expose gauge values");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void turretRorControlAndModeCommands(GameTestHelper h) {
        Level level = h.getLevel();
        h.setBlock(REL, Turret2Registration.TURRET_ARTY.get());
        TurretArtyEntity arty = (TurretArtyEntity) level.getBlockEntity(h.absolutePos(REL));
        h.setBlock(REL.east(), Turret2Registration.TURRET_HIMARS.get());
        TurretHimarsEntity himars = (TurretHimarsEntity) level.getBlockEntity(h.absolutePos(REL.east()));
        check(h, arty != null && himars != null, "turret entities placed");
        check(h, RadioEndpoint.controller(arty) == arty && RadioEndpoint.controller(himars) == himars, "turret RoR controller target");
        arty.runRORFunction("FUN:setactive", new String[]{"1"});
        check(h, arty.isOn, "FUN:setactive 1");
        arty.runRORFunction("FUN:setactive", new String[]{"0"});
        check(h, !arty.isOn, "FUN:setactive 0");
        arty.runRORFunction("FUN:targetplayers", new String[]{"1"});
        arty.runRORFunction("FUN:targetanimals", new String[]{"1"});
        arty.runRORFunction("FUN:targetmobs", new String[]{"0"});
        arty.runRORFunction("FUN:targetmachines", new String[]{"0"});
        check(h, arty.targetPlayers && arty.targetAnimals && !arty.targetMobs && !arty.targetMachines, "target flag functions");
        arty.runRORFunction("FUN:targetplayers", new String[]{"notanumber"});
        check(h, arty.targetPlayers, "malformed target flag ignored");
        arty.runRORFunction("FUN:setmode", new String[]{"2"});
        check(h, arty.mode == TurretArtyEntity.MODE_MANUAL, "arty FUN:setmode 2");
        boolean threw = false;
        try {
            arty.runRORFunction("FUN:setmode", new String[]{"3"});
        } catch (RORFunctionException ex) {
            threw = true;
        }
        check(h, threw && arty.mode == 2, "arty setmode out of range");
        arty.runRORFunction("FUN:enqueue", new String[]{"5", "10", "6"});
        check(h, arty.targetQueue.size() == 1 && arty.targetQueue.get(0).x == 5.5D
                && arty.targetQueue.get(0).y == 10D && arty.targetQueue.get(0).z == 6.5D, "arty FUN:enqueue target");
        RadioEndpoint.dispatch(arty, "setactive!1");
        check(h, arty.isOn, "RadioEndpoint.dispatch lower-case command");
        himars.runRORFunction("FUN:setmanual", new String[]{"1"});
        check(h, himars.mode == TurretHimarsEntity.MODE_MANUAL, "himars FUN:setmanual 1");
        threw = false;
        try {
            himars.runRORFunction("FUN:setmanual", new String[]{"2"});
        } catch (RORFunctionException ex) {
            threw = true;
        }
        check(h, threw && himars.mode == 1, "himars setmanual out of range");
        check(h, arty.getFunctionInfo().length >= 7 && himars.getFunctionInfo().length >= 7, "turret function info");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void microwaveOcCallbacksRemainAvailable(GameTestHelper h) {
        BlockEntity be = place(h, KeyForgeMiscRegistration.MACHINE_MICROWAVE.get());
        check(h, be instanceof MicrowaveEntity, "microwave entity");
        MicrowaveEntity microwave = (MicrowaveEntity) be;
        try {
            check(h, "ntm_microwave".equals(microwave.componentName())
                    && List.of(microwave.methods()).equals(List.of("test", "variableget", "variableset")), "microwave component");
            check(h, "This is a testing device for everything OC.".equals(microwave.invoke("test", new ComputerPeripheral.Arguments())[0]),
                    "microwave test callback");
            microwave.invoke("variableset", new ComputerPeripheral.Arguments(9));
            check(h, microwave.speed == 5, "microwave setter clamps 0..5");
            Object[] getter = microwave.invoke("variableget", new ComputerPeripheral.Arguments());
            check(h, Integer.valueOf(5).equals(getter[0]) && "test of the `getter` callback function".equals(getter[1]),
                    "microwave getter values");
        } catch (Exception ex) {
            check(h, false, "microwave peripheral threw " + ex);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "rtty1")
    public static void documentedBoundariesAndAbsentOcDependencies(GameTestHelper h) throws Exception {
        boolean ocPresent;
        try {
            Class.forName("li.cil.oc.api.Network");
            ocPresent = true;
        } catch (ClassNotFoundException ex) {
            ocPresent = false;
        }
        check(h, !ocPresent, "OpenComputers unexpectedly present on this test classpath");
        check(h, ForgeRegistries.ITEMS.containsKey(ResourceLocation.fromNamespaceAndPath("hbm", "rtty_card")),
                "rtty_card must exist without OpenComputers");
        check(h, !HbmPort.class.getName().contains("oc"), "sanity");
        String notes = Files.readString(root().resolve("merge/rtty1/NOTES.md"), StandardCharsets.UTF_8);
        for (String needle : List.of("OC-only boundary", "rtty_card", "AUTOCAL", "TELEX", "SatelliteRelay",
                "PneumaticEntity", "FluidCounterValveEntity", "DuctEntity", "TurretEntity", "rtty_pager", "rtty_designator")) {
            check(h, notes.contains(needle), "NOTES boundary table missing " + needle);
        }
        check(h, ROR.parseBool("on") && !ROR.parseBool("OFF") && ROR.parseInt("4.6") == 5, "ROR parsing helpers");
        check(h, ROR.parseInt("7", 0, 10) == 7, "ROR range parse");
        boolean threw = false;
        try { ROR.parseInt("11", 0, 10); } catch (RORFunctionException ex) { threw = true; }
        check(h, threw, "ROR out of range parse");
        check(h, ROR.getCommand("MyFunc!1:2").equals("myfunc") && ROR.getParams("MyFunc!1:2").length == 2, "ROR command splitting");
        h.succeed();
    }
}
