package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.material.ore.BasaltAsbestosOreBlock;
import com.hbm.port.material.outgas.OutgasBlock;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Inventory and world behaviour compared with the original ore hazard registrations. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RemainingOreHazardsGameTests {
    private static final String[] CRYSTALS = {"crystal_uranium", "crystal_thorium", "crystal_plutonium",
            "crystal_schraranium", "crystal_schrabidium", "crystal_trixite"};
    private static final float[] CRYSTAL_RADS = {3.5F, 1F, 75F, 15F, 150F, 250F};
    private static final String[] EXEMPT_ORES = {"ore_uranium", "ore_thorium", "ore_uranium_scorched",
            "ore_nether_uranium", "ore_nether_uranium_scorched", "ore_gneiss_uranium",
            "ore_gneiss_uranium_scorched", "ore_sellafield_uranium_scorched"};
    private static final String[] BLINDING_ITEMS = {"nugget_schrabidium", "billet_schrabidium", "ingot_schrabidium",
            "powder_schrabidium", "plate_schrabidium", "block_schrabidium", "nugget_solinium", "billet_solinium",
            "ingot_solinium", "block_solinium", "ingot_schrabidate", "powder_schrabidate", "block_schrabidate",
            "ingot_schraranium", "block_schraranium", "ore_schrabidium", "ore_nether_schrabidium",
            "ore_gneiss_schrabidium", "ore_sellafield_schrabidium"};
    private static final int[] BLINDING_TICKS = {5, 25, 50, 150, 50, 500, 5, 25, 50, 500, 50, 150, 500,
            50, 500, 50, 50, 50, 50};

    private static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }

    private static ItemStack stack(String path) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(id(path)));
        if (stack.isEmpty()) throw new IllegalStateException("Missing test item " + path);
        return stack;
    }

    private static Block block(String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(path));
        if (block == null || block == Blocks.AIR) throw new IllegalStateException("Missing test block " + path);
        return block;
    }

    private static Player holder(GameTestHelper h, ItemStack stack) {
        Player player = h.makeMockSurvivalPlayer();
        player.tickCount = 400;
        player.getInventory().items.set(0, stack);
        return player;
    }

    private static boolean hasWarning(ItemStack stack, Player player, String key) {
        List<Component> tooltip = new ArrayList<>();
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(stack, player, tooltip, TooltipFlag.Default.NORMAL));
        String warning = "[" + Component.translatable(key).getString() + "]";
        return tooltip.stream().anyMatch(line -> line.getString().equals(warning));
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void basaltAsbestosReleasesDustWhenActuallyMined(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        var player = FakePlayerFactory.getMinecraft(level);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_PICKAXE));
        level.setBlockAndUpdate(pos, block("ore_basalt_asbestos").defaultBlockState());
        h.assertTrue(player.gameMode.destroyBlock(pos), "the player must successfully mine basalt asbestos");
        h.assertTrue(level.getBlockState(pos).is(GasesRegistration.GAS_ASBESTOS.get()),
                "mined basalt asbestos must leave a harmful gas block");
        Player exposed = h.makeMockSurvivalPlayer();
        level.getBlockState(pos).entityInside(level, pos, exposed);
        h.assertTrue(GasExposure.getAsbestos(exposed) == 1, "the emitted dust must damage lungs");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void basaltAsbestosSilkHarvestAndOtherBasaltOresDoNotEmitDust(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        var player = FakePlayerFactory.getMinecraft(level);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, silk);
        level.setBlockAndUpdate(pos, block("ore_basalt_asbestos").defaultBlockState());
        h.assertTrue(player.gameMode.destroyBlock(pos), "Silk Touch mining must succeed");
        h.assertTrue(level.getBlockState(pos).isAir(), "Silk Touch must bypass asbestos harvest dust");
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_PICKAXE));
        for (String ore : List.of("ore_basalt_sulfur", "ore_basalt_fluorite", "ore_basalt_gem", "ore_basalt_molysite")) {
            level.setBlockAndUpdate(pos, block(ore).defaultBlockState());
            h.assertTrue(player.gameMode.destroyBlock(pos), ore + " mining must succeed");
            h.assertTrue(level.getBlockState(pos).isAir(), ore + " must not invent asbestos dust");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void walkingOnBasaltAsbestosEmitsAboveButNotThroughCeilings(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        Block ore = block("ore_basalt_asbestos");
        var state = ore.defaultBlockState();
        h.assertTrue(ore instanceof BasaltAsbestosOreBlock && !state.isRandomlyTicking(),
                "basalt asbestos has walking/harvest hooks, not the ordinary ore's random outgassing");
        level.setBlockAndUpdate(pos, state);
        Player walker = h.makeMockSurvivalPlayer();
        level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        for (int i = 0; i < 200; i++) ore.stepOn(level, pos, state, walker);
        h.assertTrue(level.getBlockState(pos.above()).is(Blocks.STONE), "dust must not overwrite a ceiling");
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 200; i++) ore.stepOn(level, pos, state, walker);
        h.assertTrue(level.getBlockState(pos.above()).is(GasesRegistration.GAS_ASBESTOS.get()),
                "walking must emit asbestos above the ore");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void originalBlindingMaterialsApplyTheShapeScaledDurationAndWarning(GameTestHelper h) {
        for (int i = 0; i < BLINDING_ITEMS.length; i++) {
            ItemStack item = stack(BLINDING_ITEMS[i]);
            Player player = holder(h, item);
            ItemHazards.applyInventory(player);
            var blindness = player.getEffect(MobEffects.BLINDNESS);
            h.assertTrue(blindness != null && blindness.getDuration() == BLINDING_TICKS[i]
                    && blindness.getAmplifier() == 0, BLINDING_ITEMS[i] + " must apply the original blinding duration");
            h.assertTrue(hasWarning(item, player, "trait.blinding"), BLINDING_ITEMS[i] + " must show the blinding warning");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void lightProtectionBlocksBlindingWithoutRemovingRadiation(GameTestHelper h) {
        Player player = holder(h, stack("ore_schrabidium"));
        player.setItemSlot(EquipmentSlot.HEAD, stack("asbestos_helmet"));
        ItemHazards.applyInventory(player);
        h.assertTrue(!player.hasEffect(MobEffects.BLINDNESS), "LIGHT protection must stop ore blindness");
        h.assertTrue(EntityRadiation.getRadiation(player) > 0F, "LIGHT protection must not remove the radiation hazard");
        player.setItemSlot(EquipmentSlot.HEAD, stack("mask_rag"));
        ItemHazards.applyInventory(player);
        h.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "a particle rag must not stop bright materials");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void radioactiveCrystalsIrradiateAtTheirOriginalRatesAndShowWarnings(GameTestHelper h) {
        for (int i = 0; i < CRYSTALS.length; i++) {
            ItemStack crystal = stack(CRYSTALS[i]);
            crystal.setCount(4);
            Player player = holder(h, crystal);
            h.assertTrue(Math.abs(HazardRegistry.getRadiation(crystal) - CRYSTAL_RADS[i]) < 0.0001F,
                    CRYSTALS[i] + " must use the original crystal factor of ten");
            ItemHazards.applyInventory(player);
            h.assertTrue(Math.abs(EntityRadiation.getRadiation(player) - CRYSTAL_RADS[i] * 4 / 20F) < 0.0001F,
                    CRYSTALS[i] + " must apply radiation to its holder each tick");
            h.assertTrue(hasWarning(crystal, player, "trait.radioactive"), CRYSTALS[i] + " must show its radiation warning");
            h.assertTrue(!player.hasEffect(MobEffects.BLINDNESS), "radiation-only crystals must not inherit raw-material blindness");
        }
        h.assertTrue(HazardRegistry.getRadiation(stack("crystal_iron")) == 0F, "stable crystals must remain non-radioactive");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void radiationGemAndItsOreBothIrradiateAtTwentyFiveRadsPerSecond(GameTestHelper h) {
        for (String id : List.of("gem_rad", "ore_sellafield_radgem")) {
            ItemStack item = stack(id);
            Player player = holder(h, item);
            h.assertTrue(HazardRegistry.getRadiation(item) == 25F, id + " must have 25 RAD/s per item");
            ItemHazards.applyInventory(player);
            h.assertTrue(Math.abs(EntityRadiation.getRadiation(player) - 1.25F) < 0.0001F,
                    id + " must irradiate its holder");
            h.assertTrue(hasWarning(item, player, "trait.radioactive"), id + " must show its hazard");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void uraniumAndThoriumOreExemptionsDoNotExemptRefinedMaterials(GameTestHelper h) {
        for (String id : EXEMPT_ORES) {
            ItemStack item = stack(id);
            Player player = holder(h, item);
            ItemHazards.applyInventory(player);
            h.assertTrue(HazardRegistry.getRadiation(item) == 0F && EntityRadiation.getRadiation(player) == 0F,
                    id + " must retain the original carried-item blacklist");
            h.assertTrue(!hasWarning(item, player, "trait.radioactive"), id + " must not claim a carried radiation hazard");
        }
        for (String id : List.of("ingot_uranium", "powder_uranium", "block_uranium", "ingot_th232", "powder_thorium",
                "block_thorium", "ore_nether_plutonium", "ore_schrabidium")) {
            Player player = holder(h, stack(id));
            ItemHazards.applyInventory(player);
            h.assertTrue(EntityRadiation.getRadiation(player) > 0F, id + " must keep irradiating its holder");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remainingorehazards")
    public static void exemptUraniumOresStillEmitHarmfulRadonInTheWorld(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        for (String id : List.of("ore_uranium", "ore_uranium_scorched", "ore_nether_uranium",
                "ore_nether_uranium_scorched", "ore_gneiss_uranium", "ore_gneiss_uranium_scorched")) {
            Block ore = block(id);
            h.assertTrue(ore instanceof OutgasBlock, id + " must keep its independent radon source");
            for (Direction dir : Direction.values()) level.setBlockAndUpdate(pos.relative(dir), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos, ore.defaultBlockState());
            ore.randomTick(ore.defaultBlockState(), level, pos, level.random);
            h.assertTrue(java.util.Arrays.stream(Direction.values()).anyMatch(dir ->
                    level.getBlockState(pos.relative(dir)).is(GasesRegistration.GAS_RADON.get())), id + " must emit radon");
        }
        Player player = holder(h, ItemStack.EMPTY);
        var radon = GasesRegistration.GAS_RADON.get().defaultBlockState();
        radon.entityInside(level, pos, player);
        h.assertTrue(EntityRadiation.getRadiation(player) > 0F && GasExposure.getAsbestos(player) == 1,
                "radon must still irradiate and damage the lungs of an unprotected player");
        h.succeed();
    }
}
