package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.item.leftovers.LeftoversRegistration;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Radioactive and hot items hurt their holder; the reacher softens it. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemHazardsGameTests {
    private static ItemStack stack(String id, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        return new ItemStack(item, count);
    }

    @GameTest(template = "empty")
    public static void radioactiveItemsIrradiateTheHolderAndTheReacherHelps(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.tickCount = 400;
        player.getInventory().add(stack("ingot_u233", 8));
        float before = EntityRadiation.getRadiation(player);
        ItemHazards.applyInventory(player);
        float plain = EntityRadiation.getRadiation(player) - before;
        if (plain <= 0F) { h.fail("A stack of U233 irradiates its holder"); return; }

        Player guarded = h.makeMockSurvivalPlayer();
        guarded.tickCount = 400;
        guarded.getInventory().add(stack("ingot_u233", 8));
        guarded.getInventory().add(new ItemStack(LeftoversRegistration.REACHER.get()));
        float start = EntityRadiation.getRadiation(guarded);
        ItemHazards.applyInventory(guarded);
        float reduced = EntityRadiation.getRadiation(guarded) - start;
        if (reduced <= 0F || reduced >= plain) { h.fail("The reacher reduces the dose: " + reduced + " vs " + plain); return; }
        if (ItemHazards.squirt(1D) <= 0D || ItemHazards.squirt(1D) >= 1D) { h.fail("squirt is the original curve"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void hotItemsIgniteUnlessReacher(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.getInventory().add(stack("debris_graphite", 1));
        ItemHazards.applyInventory(player);
        if (!player.isOnFire()) { h.fail("A hot item sets its holder on fire"); return; }
        Player guarded = h.makeMockSurvivalPlayer();
        guarded.getInventory().add(stack("debris_graphite", 1));
        guarded.getInventory().add(new ItemStack(LeftoversRegistration.REACHER.get()));
        ItemHazards.applyInventory(guarded);
        if (guarded.isOnFire()) { h.fail("The reacher stops the fire"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dustBlindingAndExplosivesAffectTheHolder(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.getInventory().add(stack("cell_sas3", 1));
        ItemHazards.applyInventory(player);
        if (!player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)) { h.fail("A star blaster cell blinds its holder"); return; }
        Player dusty = h.makeMockSurvivalPlayer();
        dusty.getInventory().add(stack("powder_coltan_ore", 1));
        ItemHazards.applyInventory(dusty);
        if (com.hbm.port.block.gases.GasExposure.getAsbestos(dusty) <= 0) { h.fail("Coltan dust is an asbestos hazard"); return; }
        Player burning = h.makeMockSurvivalPlayer();
        burning.setSecondsOnFire(3);
        burning.getInventory().add(new ItemStack(net.minecraft.world.item.Items.GUNPOWDER, 4));
        ItemHazards.applyInventory(burning);
        if (burning.getInventory().contains(new ItemStack(net.minecraft.world.item.Items.GUNPOWDER))) { h.fail("Gunpowder detonates on a burning holder"); return; }
        if (ItemHazards.level(stack("holotape_damaged", 1), ItemHazards.Kind.DIGAMMA) != 1000F) { h.fail("Damaged holotape is a digamma source"); return; }
        h.succeed();
    }
}
