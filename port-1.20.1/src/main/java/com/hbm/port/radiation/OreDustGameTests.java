package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.block.gases.LungDisease;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Regressions for mining dust, carried asbestos, and the progression of lung disease. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OreDustGameTests {
    private static ItemStack stack(String id, int count) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)), count);
        if (stack.isEmpty()) throw new IllegalStateException("Missing test item " + id);
        return stack;
    }

    private static Block block(String id) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        if (block == null || block == Blocks.AIR) throw new IllegalStateException("Missing test block " + id);
        return block;
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void miningCoalEmitsDustButNeverReplacesSolidNeighbours(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        var player = FakePlayerFactory.getMinecraft(level);
        for (Block ore : new Block[]{Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, Blocks.COAL_BLOCK, block("ore_lignite")}) {
            level.setBlockAndUpdate(pos, ore.defaultBlockState());
            for (Direction dir : Direction.values()) level.setBlockAndUpdate(pos.relative(dir), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            for (int i = 0; i < 64; i++) {
                MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, ore.defaultBlockState(), player));
            }
            h.assertTrue(level.getBlockState(pos).is(ore), "break hook must leave the mined block to vanilla");
            h.assertTrue(level.getBlockState(pos.below()).is(Blocks.STONE), "dust must not replace a solid neighbour");
            for (Direction dir : Direction.values()) {
                if (dir == Direction.DOWN) continue;
                h.assertTrue(level.getBlockState(pos.relative(dir)).is(GasesRegistration.GAS_COAL.get()),
                        ore + " must emit coal dust into adjacent air");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void cancelledBreaksAndUnrelatedOresDoNotEmitCoalDust(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        var player = FakePlayerFactory.getMinecraft(level);
        for (Direction dir : Direction.values()) level.setBlockAndUpdate(pos.relative(dir), Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 64; i++) {
            BlockEvent.BreakEvent cancelled = new BlockEvent.BreakEvent(level, pos, Blocks.COAL_ORE.defaultBlockState(), player);
            cancelled.setCanceled(true);
            MinecraftForge.EVENT_BUS.post(cancelled);
            MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, Blocks.IRON_ORE.defaultBlockState(), player));
        }
        for (Direction dir : Direction.values()) h.assertTrue(level.getBlockState(pos.relative(dir)).isAir(), "unexpected coal dust");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void asbestosMaterialsHurtTheHolderAndShowTheHazard(GameTestHelper h) {
        String[] ids = {"ingot_asbestos", "powder_asbestos", "block_asbestos", "ore_asbestos",
                "ore_gneiss_asbestos", "ore_basalt_asbestos", "stone_resource_asbestos"};
        int[] doses = {1, 3, 10, 1, 1, 1, 1};
        for (int i = 0; i < ids.length; i++) {
            Player player = h.makeMockSurvivalPlayer();
            ItemStack carried = stack(ids[i], 64);
            player.getInventory().items.set(0, carried);
            ItemHazards.applyInventory(player);
            h.assertTrue(GasExposure.getAsbestos(player) == doses[i], ids[i] + " dose is per stack, not per item");
            ArrayList<Component> tooltip = new ArrayList<>();
            MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(carried, player, tooltip, TooltipFlag.Default.NORMAL));
            h.assertTrue(tooltip.stream().anyMatch(line -> line.getString().equals("[" + Component.translatable("trait.asbestos").getString() + "]")),
                    ids[i] + " must have an asbestos warning");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void masksBlockAsbestosAndWearTheFilter(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        ItemStack mask = stack("gas_mask", 1);
        GasMaskFilters.install(mask, stack("gas_mask_filter", 1));
        player.setItemSlot(EquipmentSlot.HEAD, mask);
        player.getInventory().items.set(0, stack("powder_asbestos", 64));
        ItemHazards.applyInventory(player);
        h.assertTrue(GasExposure.getAsbestos(player) == 0, "a fine-particle filter must stop asbestos");
        h.assertTrue(GasMaskFilters.get(mask).getDamageValue() == 3, "asbestos powder must wear the installed filter by 3");
        player.setItemSlot(EquipmentSlot.HEAD, stack("mask_rag", 1));
        ItemHazards.applyInventory(player);
        h.assertTrue(GasExposure.getAsbestos(player) == 3, "a coarse-particle rag must not stop asbestos");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void coalPowderHurtsInEitherHandButOrdinaryCoalDoesNot(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.getInventory().items.set(0, new ItemStack(Items.COAL, 64));
        ItemHazards.applyInventory(player);
        h.assertTrue(GasExposure.getBlackLung(player) == 0, "ordinary coal must not become a carried dust hazard");
        player.setItemSlot(EquipmentSlot.OFFHAND, stack("powder_coal", 4));
        ItemHazards.applyInventory(player);
        h.assertTrue(GasExposure.getBlackLung(player) == 10, "offhand coal powder must apply the capped stack dose");
        player.setItemSlot(EquipmentSlot.HEAD, stack("mask_rag", 1));
        ItemHazards.applyInventory(player);
        h.assertTrue(GasExposure.getBlackLung(player) == 10, "a rag must stop carried coal dust");
        player.setItemSlot(EquipmentSlot.OFFHAND, stack("powder_asbestos", 1));
        ItemHazards.applyInventory(player);
        h.assertTrue(GasExposure.getAsbestos(player) == 3, "offhand asbestos powder must also be hazardous");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void earlyCoalDiseaseRecoversButAdvancedDiseaseAndAsbestosPersist(GameTestHelper h) {
        Cow cow = new Cow(EntityType.COW, h.getLevel());
        GasExposure.setBlackLung(cow, 71999);
        GasExposure.setAsbestos(cow, 100);
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingTickEvent(cow));
        h.assertTrue(GasExposure.getBlackLung(cow) == 71998, "early coal damage must recover by one per living tick");
        h.assertTrue(GasExposure.getAsbestos(cow) == 100, "asbestos must not heal on its own");
        GasExposure.setBlackLung(cow, 72000);
        LungDisease.tick(cow);
        h.assertTrue(GasExposure.getBlackLung(cow) == 72000, "coal damage at 50% must stop recovering");
        GasExposure.setBlackLung(cow, 1);
        LungDisease.tick(cow);
        LungDisease.tick(cow);
        h.assertTrue(GasExposure.getBlackLung(cow) == 0, "recovery must stop at zero");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void diseaseSeverityCombinesBothExposuresAndUsesStrictThresholds(GameTestHelper h) {
        Cow cow = new Cow(EntityType.COW, h.getLevel());
        GasExposure.setAsbestos(cow, 54000);
        LungDisease.tick(cow);
        h.assertTrue(!cow.hasEffect(MobEffects.WEAKNESS), "exactly 75% must not cause weakness");
        GasExposure.setAsbestos(cow, 54001);
        LungDisease.tick(cow);
        h.assertTrue(cow.getEffect(MobEffects.WEAKNESS).getAmplifier() == 2
                && cow.getEffect(MobEffects.WEAKNESS).getDuration() == 100, "over 75% must cause weakness III for 100 ticks");
        GasExposure.setAsbestos(cow, 68400);
        LungDisease.tick(cow);
        h.assertTrue(!cow.hasEffect(MobEffects.CONFUSION), "exactly 95% must not cause nausea");
        GasExposure.setAsbestos(cow, 68401);
        LungDisease.tick(cow);
        h.assertTrue(cow.getEffect(MobEffects.CONFUSION).getDuration() == 100, "over 95% must cause nausea");
        Cow combined = new Cow(EntityType.COW, h.getLevel());
        GasExposure.setBlackLung(combined, 86400);
        GasExposure.setAsbestos(combined, 43200);
        LungDisease.tick(combined);
        h.assertTrue(combined.hasEffect(MobEffects.WEAKNESS) && !combined.hasEffect(MobEffects.CONFUSION),
                "60% coal and 60% asbestos must combine into 84% severity");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void creativeModeClearsBothLungCounters(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.getAbilities().instabuild = true;
        GasExposure.setBlackLung(player, 100000);
        GasExposure.setAsbestos(player, 60000);
        LungDisease.tick(player);
        h.assertTrue(GasExposure.getBlackLung(player) == 0 && GasExposure.getAsbestos(player) == 0,
                "creative mode must clear coal and asbestos exposure");
        h.assertTrue(!player.hasEffect(MobEffects.WEAKNESS), "creative players must not develop symptoms");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void coughingStartsAfterQuarterExposureAndUsesTheOriginalCadence(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Cow cow = new Cow(EntityType.COW, level);
        GasExposure.setAsbestos(cow, 18000);
        // Match the entity's cough phase to the current tick without advancing the shared world clock.
        cow.setId((int) (level.getGameTime() % 762));
        HbmSounds.startRecording();
        try {
            LungDisease.tick(cow);
            h.assertTrue(HbmSounds.recorded().isEmpty(), "exactly 25% must not trigger a cough");
            GasExposure.setAsbestos(cow, 18001);
            LungDisease.tick(cow);
            h.assertTrue(HbmSounds.recorded().size() == 1
                    && HbmSounds.recorded().get(0).key().equals("player.cough"), "over 25% must cough on its 762-tick phase");
            cow.setId((cow.getId() + 1) % 762);
            LungDisease.tick(cow);
            h.assertTrue(HbmSounds.recorded().size() == 1, "coughs must not play every tick");
        } finally {
            HbmSounds.stopRecording();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oredust")
    public static void sootCausesCoughingUnlessMaskedButDoesNotDamageLungs(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Player player = h.makeMockSurvivalPlayer();
        BlockPos pos = h.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(pos.getX(), pos.getY(), pos.getZ());
        float before = PollutionHandler.getPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.SOOT);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.SOOT, 100F);
        player.setId((int) (level.getGameTime() % 50));
        HbmSounds.startRecording();
        try {
            LungDisease.tick(player);
            h.assertTrue(HbmSounds.recorded().size() == 1, "unprotected players must cough in heavy soot");
            h.assertTrue(GasExposure.getBlackLung(player) == 0 && GasExposure.getAsbestos(player) == 0
                    && !player.hasEffect(MobEffects.WEAKNESS), "soot alone must not become permanent lung damage");
            player.setItemSlot(EquipmentSlot.HEAD, stack("mask_rag", 1));
            LungDisease.tick(player);
            h.assertTrue(HbmSounds.recorded().size() == 1, "a rag must suppress soot coughing");
        } finally {
            HbmSounds.stopRecording();
            PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.SOOT, before);
        }
        h.succeed();
    }

    /** ItemPill/ItemCigarette: the consumables that add or clear the lung counters. */
    @GameTest(template = "empty", batch = "oredust")
    public static void lungConsumablesMatchTheOriginal(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        EntityRadiation.setRadiation(player, 0F);
        GasExposure.setBlackLung(player, 0);
        GasExposure.setAsbestos(player, 0);
        stack("cigarette", 2).finishUsingItem(h.getLevel(), player);
        h.assertTrue(GasExposure.getBlackLung(player) == 2000 && GasExposure.getAsbestos(player) == 2000
                && EntityRadiation.getRadiation(player) == 100F,
                "a cigarette must add 2000 black lung, 2000 asbestos and 100 RAD");

        GasExposure.setAsbestos(player, 5000);
        GasExposure.setBlackLung(player, 100_000);
        stack("siox", 1).finishUsingItem(h.getLevel(), player);
        h.assertTrue(GasExposure.getAsbestos(player) == 0
                && GasExposure.getBlackLung(player) == GasExposure.MAX_BLACKLUNG / 5,
                "siox must clear asbestos and cap black lung at one fifth");

        GasExposure.setAsbestos(player, 5000);
        GasExposure.setBlackLung(player, 100_000);
        EntityRadiation.setRadiation(player, 300F);
        stack("pill_herbal", 1).finishUsingItem(h.getLevel(), player);
        h.assertTrue(GasExposure.getAsbestos(player) == 0
                && GasExposure.getBlackLung(player) == GasExposure.MAX_BLACKLUNG / 5
                && EntityRadiation.getRadiation(player) == 200F,
                "the herbal pill must keep the lung reset and remove 100 RAD");
        h.succeed();
    }
}
