package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.item.leftovers.LeftoversRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemContaminationGameTests {
    private static ItemStack stack(String path, int count) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", path)), count);
        if (stack.isEmpty()) throw new IllegalStateException("Missing item " + path);
        return stack;
    }

    private static Player player(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.tickCount = 400;
        return player;
    }

    private static List<Component> tooltip(ItemStack stack, Player player) {
        List<Component> lines = new ArrayList<>();
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(stack, player, lines, TooltipFlag.Default.NORMAL));
        return lines;
    }

    private static void close(GameTestHelper h, float actual, float expected, String what) {
        h.assertTrue(Float.isFinite(actual) && Math.abs(actual - expected) < 0.0001F, what + ": " + actual + " != " + expected);
    }

    @GameTest(template = "empty", batch = "itemcontamination")
    public static void taggedVanillaCoalIrradiatesFromTheInventoryAndOffhand(GameTestHelper h) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)) {
            Player player = player(h);
            ItemStack coal = new ItemStack(Items.COAL, 8);
            coal.getOrCreateTag().putFloat("hfrHazRadiation", 2F);
            player.setItemSlot(slot, coal);
            ItemHazards.applyInventory(player);
            close(h, EntityRadiation.getRadiation(player), 0.8F, "eight contaminated coal at 2 RAD/s each");
            h.assertTrue(ItemHazards.level(coal, ItemHazards.Kind.COAL) == 0F,
                    "assigned radiation must not invent an intrinsic coal-dust hazard");
            List<Component> lines = tooltip(coal, player);
            h.assertTrue(lines.stream().anyMatch(c -> c.getString().equals("2.0RAD/s")), "per-item dose must be shown");
            h.assertTrue(lines.stream().anyMatch(c -> c.getString().equals("Stack: 16.0RAD/s")), "stack dose must be shown");
            h.assertTrue(lines.stream().anyMatch(c -> c.getContents() instanceof TranslatableContents text
                    && text.getKey().equals("hazard.item.radiation_added")), "assigned contamination must be identified");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "itemcontamination")
    public static void assignedRadiationAddsToIntrinsicRadiationAndClearsIndependently(GameTestHelper h) {
        ItemStack uranium = stack("ingot_uranium", 4);
        uranium.getOrCreateTag().putString("unrelated", "keep me");
        ItemRadiation.set(uranium, 2F);
        close(h, HazardRegistry.getRadiation(uranium), 2.35F, "intrinsic plus additional radiation");
        Player player = player(h);
        player.getInventory().items.set(0, uranium);
        ItemHazards.applyInventory(player);
        close(h, EntityRadiation.getRadiation(player), 0.47F, "combined stack dose");
        ItemRadiation.set(uranium, 0F);
        close(h, HazardRegistry.getRadiation(uranium), 0.35F, "clearing contamination must keep intrinsic radiation");
        h.assertTrue(uranium.getTag().getString("unrelated").equals("keep me"), "clearing must preserve unrelated NBT");
        h.assertTrue(!uranium.getTag().contains(ItemRadiation.NBT_KEY), "zero must remove the contamination tag");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "itemcontamination")
    public static void contaminationSurvivesSavingSplittingAndInventoryPackets(GameTestHelper h) {
        ItemStack coal = new ItemStack(Items.COAL, 12);
        ItemRadiation.set(coal, 1.25F);
        ItemStack loaded = ItemStack.of(coal.save(new CompoundTag()));
        ItemStack split = loaded.split(4);
        close(h, HazardRegistry.getRadiation(split), 1.25F, "split items keep the per-item dose");
        close(h, ItemHazards.radiationPerTick(loaded, false) + ItemHazards.radiationPerTick(split, false),
                0.75F, "splitting must conserve the total dose");
        FriendlyByteBuf packet = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.writeItem(split);
            ItemStack received = packet.readItem();
            close(h, HazardRegistry.getRadiation(received), 1.25F, "client inventory packets retain contamination");
            h.assertTrue(received.getCount() == 4, "packet must keep the stack size");
        } finally {
            packet.release();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "itemcontamination")
    public static void malformedContaminationCannotHealOrPoisonRadiationCounters(GameTestHelper h) {
        ItemStack plain = new ItemStack(Items.COAL);
        HazardRegistry.getRadiation(plain);
        tooltip(plain, player(h));
        h.assertTrue(!plain.hasTag(), "reading a clean item must not create NBT");
        for (float invalid : new float[]{-1F, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            ItemStack coal = new ItemStack(Items.COAL);
            coal.getOrCreateTag().putFloat(ItemRadiation.NBT_KEY, invalid);
            Player player = player(h);
            player.getInventory().items.set(0, coal);
            ItemHazards.applyInventory(player);
            close(h, EntityRadiation.getRadiation(player), 0F, "invalid NBT must not affect radiation");
            boolean rejected = false;
            try { ItemRadiation.set(coal, invalid); } catch (IllegalArgumentException expected) { rejected = true; }
            h.assertTrue(rejected, "the assignment API must reject invalid doses");
        }
        plain.getOrCreateTag().putString(ItemRadiation.NBT_KEY, "2.0");
        close(h, HazardRegistry.getRadiation(plain), 0F, "string tags are not numeric contamination");
        plain.getOrCreateTag().putInt(ItemRadiation.NBT_KEY, 2);
        close(h, HazardRegistry.getRadiation(plain), 2F, "numeric command tags are accepted");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "itemcontamination")
    public static void assignedRadiationUsesExistingReacherAndCreativeProtection(GameTestHelper h) {
        ItemStack coal = new ItemStack(Items.COAL, 8);
        ItemRadiation.set(coal, 2F);
        Player plain = player(h);
        plain.getInventory().items.set(0, coal.copy());
        ItemHazards.applyInventory(plain);
        Player protectedPlayer = player(h);
        protectedPlayer.getInventory().items.set(0, coal.copy());
        protectedPlayer.getInventory().items.set(1, new ItemStack(LeftoversRegistration.REACHER.get()));
        ItemHazards.applyInventory(protectedPlayer);
        h.assertTrue(EntityRadiation.getRadiation(protectedPlayer) > 0F
                && EntityRadiation.getRadiation(protectedPlayer) < EntityRadiation.getRadiation(plain),
                "reacher must reduce assigned radiation");
        Player creative = h.makeMockPlayer();
        creative.tickCount = 400;
        creative.getAbilities().instabuild = true;
        h.assertTrue(creative.isCreative(), "the immunity check needs a creative-mode test player");
        creative.getInventory().items.set(0, coal.copy());
        ItemHazards.applyInventory(creative);
        close(h, EntityRadiation.getRadiation(creative), 0F, "creative immunity");
        ItemStack exempt = stack("ore_uranium", 1);
        ItemRadiation.set(exempt, 2F);
        close(h, HazardRegistry.getRadiation(exempt), 0F, "the original raw-ore blacklist precedes NBT transformers");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "itemcontamination")
    public static void dustTooltipsMatchActualExposureIncludingCapsAndIntegerRounding(GameTestHelper h) {
        String[] ids = {"powder_coal", "powder_coal", "powder_coal_tiny", "powder_coal_tiny",
                "powder_asbestos", "powder_asbestos", "block_asbestos"};
        int[] counts = {1, 64, 1, 4, 1, 64, 64};
        int[] tickDoses = {3, 10, 0, 1, 3, 3, 10};
        for (int i = 0; i < ids.length; i++) {
            boolean coal = ids[i].contains("coal");
            ItemHazards.Kind kind = coal ? ItemHazards.Kind.COAL : ItemHazards.Kind.ASBESTOS;
            ItemStack dust = stack(ids[i], counts[i]);
            Player player = player(h);
            player.getInventory().items.set(0, dust);
            ItemHazards.applyInventory(player);
            int actual = coal ? com.hbm.port.block.gases.GasExposure.getBlackLung(player)
                    : com.hbm.port.block.gases.GasExposure.getAsbestos(player);
            h.assertTrue(actual == tickDoses[i], ids[i] + " actual exposure must keep original arithmetic");
            int rate = tickDoses[i] * 20;
            String key = coal ? "hazard.item.coal_rate" : "hazard.item.asbestos_rate";
            List<Component> lines = tooltip(dust, player);
            h.assertTrue(lines.stream().anyMatch(c -> c.getContents() instanceof TranslatableContents text
                    && text.getKey().equals(key) && text.getArgs().length == 1 && text.getArgs()[0].equals(rate)),
                    "the displayed exposure must match the stack's actual dose, including caps and rounding");
        }
        h.succeed();
    }
}
