package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Item shapes beyond powders: every billet, the schrabidium plates, the lithium forms and the
 * RBMK fuel rods keep the hazards the 1.7.10 {@code HazardRegistry}/{@code OreDictManager}
 * registered for them.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MaterialShapeHazardsGameTests {
    private static final float EPS = 0.001F;

    private record Expected(String id, float rad, float hot, float hydro, float blinding) { }

    /** Billet hazards from the material entries and {@code HazardRegistry} lines 211-319. */
    private static final Expected[] BILLETS = {
            new Expected("billet_actinium", 15F, 0F, 0F, 0F),
            new Expected("billet_am241", 4.25F, 0F, 0F, 0F),
            new Expected("billet_am242", 4.75F, 0F, 0F, 0F),
            new Expected("billet_am_mix", 4.5F, 0F, 0F, 0F),
            new Expected("billet_americium_fuel", 2.375F, 0F, 0F, 0F),
            new Expected("billet_au198", 250F, 2.5F, 0F, 0F),
            new Expected("billet_balefire_gold", 250F, 0F, 0F, 0F),
            new Expected("billet_co60", 15F, 0.5F, 0F, 0F),
            new Expected("billet_flashlead", 6250F, 7F, 0F, 0F),
            new Expected("billet_gh336", 2.5F, 0F, 0F, 0F),
            new Expected("billet_hes", 2.925F, 0F, 0F, 0F),
            new Expected("billet_les", 2.925F, 0F, 0F, 0F),
            new Expected("billet_mox_fuel", 1.25F, 0F, 0F, 0F),
            new Expected("billet_neptunium", 1.25F, 0F, 0F, 0F),
            new Expected("billet_neptunium_fuel", 0.75F, 0F, 0F, 0F),
            new Expected("billet_nuclear_waste", 7.5F, 0F, 0F, 0F),
            new Expected("billet_pb209", 5000F, 3.5F, 0F, 25F),
            new Expected("billet_plutonium", 3.75F, 0F, 0F, 0F),
            new Expected("billet_plutonium_fuel", 2.125F, 0F, 0F, 0F),
            new Expected("billet_po210be", 112.5F, 0F, 0F, 0F),
            new Expected("billet_polonium", 37.5F, 1.5F, 0F, 0F),
            new Expected("billet_pu238", 5F, 1.5F, 0F, 0F),
            new Expected("billet_pu238be", 15F, 0F, 0F, 0F),
            new Expected("billet_pu239", 2.5F, 0F, 0F, 0F),
            new Expected("billet_pu240", 3.75F, 0F, 0F, 0F),
            new Expected("billet_pu241", 12.5F, 0F, 0F, 0F),
            new Expected("billet_pu_mix", 3.125F, 0F, 0F, 0F),
            new Expected("billet_ra226", 3.75F, 0F, 0F, 0F),
            new Expected("billet_ra226be", 11.25F, 0F, 0F, 0F),
            new Expected("billet_schrabidium", 7.5F, 0F, 0F, 25F),
            new Expected("billet_schrabidium_fuel", 2.925F, 0F, 0F, 2.5F),
            new Expected("billet_solinium", 8.75F, 0F, 0F, 25F),
            new Expected("billet_sr90", 7.5F, 0.5F, 0.5F, 0F),
            new Expected("billet_technetium", 1.375F, 0F, 0F, 0F),
            new Expected("billet_th232", 0.05F, 0F, 0F, 0F),
            new Expected("billet_thorium_fuel", 0.875F, 0F, 0F, 0F),
            new Expected("billet_u233", 2.5F, 0F, 0F, 0F),
            new Expected("billet_u235", 0.5F, 0F, 0F, 0F),
            new Expected("billet_u238", 0.125F, 0F, 0F, 0F),
            new Expected("billet_uranium", 0.175F, 0F, 0F, 0F),
            new Expected("billet_uranium_fuel", 0.25F, 0F, 0F, 0F),
            new Expected("billet_uzh", 0.0625F, 0F, 0F, 0F),
    };

    /** Nugget hazards from the material entries (shape factor 0.1). */
    private static final Expected[] NUGGETS = {
            new Expected("nugget_actinium", 3F, 0F, 0F, 0F),
            new Expected("nugget_am241", 0.85F, 0F, 0F, 0F),
            new Expected("nugget_am242", 0.95F, 0F, 0F, 0F),
            new Expected("nugget_am_mix", 0.9F, 0F, 0F, 0F),
            new Expected("nugget_americium_fuel", 0.475F, 0F, 0F, 0F),
            new Expected("nugget_au198", 50F, 0.5F, 0F, 0F),
            new Expected("nugget_co60", 3F, 0.1F, 0F, 0F),
            new Expected("nugget_gh336", 0.5F, 0F, 0F, 0F),
            new Expected("nugget_hes", 0.585F, 0F, 0F, 0F),
            new Expected("nugget_les", 0.585F, 0F, 0F, 0F),
            new Expected("nugget_mox_fuel", 0.25F, 0F, 0F, 0F),
            new Expected("nugget_neptunium", 0.25F, 0F, 0F, 0F),
            new Expected("nugget_neptunium_fuel", 0.15F, 0F, 0F, 0F),
            new Expected("nugget_pb209", 1000F, 0.7F, 0F, 5F),
            new Expected("nugget_plutonium", 0.75F, 0F, 0F, 0F),
            new Expected("nugget_plutonium_fuel", 0.425F, 0F, 0F, 0F),
            new Expected("nugget_polonium", 7.5F, 0.3F, 0F, 0F),
            new Expected("nugget_pu238", 1F, 0.3F, 0F, 0F),
            new Expected("nugget_pu239", 0.5F, 0F, 0F, 0F),
            new Expected("nugget_pu240", 0.75F, 0F, 0F, 0F),
            new Expected("nugget_pu241", 2.5F, 0F, 0F, 0F),
            new Expected("nugget_pu_mix", 0.625F, 0F, 0F, 0F),
            new Expected("nugget_ra226", 0.75F, 0F, 0F, 0F),
            new Expected("nugget_schrabidium", 1.5F, 0F, 0F, 5F),
            new Expected("nugget_schrabidium_fuel", 0.585F, 0F, 0F, 0.5F),
            new Expected("nugget_solinium", 1.75F, 0F, 0F, 5F),
            new Expected("nugget_sr90", 1.5F, 0.1F, 0.1F, 0F),
            new Expected("nugget_technetium", 0.275F, 0F, 0F, 0F),
            new Expected("nugget_th232", 0.01F, 0F, 0F, 0F),
            new Expected("nugget_thorium_fuel", 0.175F, 0F, 0F, 0F),
            new Expected("nugget_u233", 0.5F, 0F, 0F, 0F),
            new Expected("nugget_u235", 0.1F, 0F, 0F, 0F),
            new Expected("nugget_u238", 0.025F, 0F, 0F, 0F),
            new Expected("nugget_uranium", 0.035F, 0F, 0F, 0F),
            new Expected("nugget_uranium_fuel", 0.05F, 0F, 0F, 0F),
    };

    /** Fresh RBMK rod radiation, from {@code HazardRegistry.registerRBMKRod} lines 363-394. */
    private static final String[][] RBMK_RODS = {
            {"rbmk_fuel_ueu", "1.4"}, {"rbmk_fuel_meu", "2"}, {"rbmk_fuel_heu233", "20"},
            {"rbmk_fuel_heu235", "4"}, {"rbmk_fuel_uzh", "0.5"}, {"rbmk_fuel_thmeu", "7"},
            {"rbmk_fuel_lep", "17"}, {"rbmk_fuel_mep", "25"}, {"rbmk_fuel_hep", "20"},
            {"rbmk_fuel_hep241", "100"}, {"rbmk_fuel_lea", "19"}, {"rbmk_fuel_mea", "36"},
            {"rbmk_fuel_hea241", "34"}, {"rbmk_fuel_hea242", "38"}, {"rbmk_fuel_men", "6"},
            {"rbmk_fuel_hen", "10"}, {"rbmk_fuel_mox", "10"}, {"rbmk_fuel_les", "23.4"},
            {"rbmk_fuel_mes", "23.4"}, {"rbmk_fuel_hes", "23.4"}, {"rbmk_fuel_leaus", "0"},
            {"rbmk_fuel_heaus", "0"}, {"rbmk_fuel_po210be", "900"}, {"rbmk_fuel_ra226be", "90"},
            {"rbmk_fuel_pu238be", "120"}, {"rbmk_fuel_balefire_gold", "2000"},
            {"rbmk_fuel_flashlead", "50000"}, {"rbmk_fuel_balefire", "1200000"},
            {"rbmk_fuel_zfb_bismuth", "10"}, {"rbmk_fuel_zfb_pu241", "2"},
            {"rbmk_fuel_zfb_am_mix", "10"}, {"rbmk_fuel_drx", "1200000"},
    };

    private static ItemStack stack(GameTestHelper h, String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        if (item == null) throw new IllegalStateException("Missing test item " + id);
        return new ItemStack(item);
    }

    private static void expect(GameTestHelper h, String label, float actual, float expected) {
        if (Math.abs(actual - expected) > EPS) h.fail(label + " is " + actual + ", expected " + expected);
    }

    private static void expectKind(GameTestHelper h, ItemStack stack, ItemHazards.Kind kind, float expected) {
        expect(h, stack.getDescriptionId() + " " + kind, ItemHazards.level(stack, kind), expected);
    }

    @GameTest(template = "empty")
    public static void everyBilletKeepsItsOriginalHazards(GameTestHelper h) {
        checkShapeTree(h, BILLETS, "billet_");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyNuggetKeepsItsOriginalHazards(GameTestHelper h) {
        checkShapeTree(h, NUGGETS, "nugget_");
        h.succeed();
    }

    private static void checkShapeTree(GameTestHelper h, Expected[] table, String prefix) {
        Map<String, Expected> expected = new HashMap<>();
        for (Expected row : table) expected.put(row.id(), row);

        for (Expected row : table) {
            ItemStack stack = stack(h, row.id());
            expect(h, row.id() + " radiation", HazardRegistry.getRadiation(stack), row.rad());
            expect(h, row.id() + " hot", ItemHazards.hot(stack), row.hot());
            expectKind(h, stack, ItemHazards.Kind.HYDROACTIVE, row.hydro());
            expectKind(h, stack, ItemHazards.Kind.BLINDING, row.blinding());
        }

        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace()) || !key.getPath().startsWith(prefix)) continue;
            if (expected.containsKey(key.getPath())) continue;
            ItemStack stack = new ItemStack(item);
            boolean hazardous = HazardRegistry.getRadiation(stack) > 0F || ItemHazards.hot(stack) > 0F;
            for (ItemHazards.Kind kind : ItemHazards.Kind.values()) hazardous |= ItemHazards.level(stack, kind) > 0F;
            if (hazardous) h.fail(key.getPath() + " has a hazard that is not in the original table");
        }
    }

    @GameTest(template = "empty")
    public static void schrabidiumPlatesAndLithiumFormsKeepTheirHazards(GameTestHelper h) {
        expect(h, "plate_schrabidium radiation", HazardRegistry.getRadiation(stack(h, "plate_schrabidium")), 15F);
        expect(h, "plate_cast_schrabidium radiation", HazardRegistry.getRadiation(stack(h, "plate_cast_schrabidium")), 45F);
        expectKind(h, stack(h, "plate_schrabidium"), ItemHazards.Kind.BLINDING, 50F);

        expectKind(h, stack(h, "lithium"), ItemHazards.Kind.HYDROACTIVE, 1F);
        expectKind(h, stack(h, "block_lithium"), ItemHazards.Kind.HYDROACTIVE, 10F);
        expectKind(h, stack(h, "ore_gneiss_lithium"), ItemHazards.Kind.HYDROACTIVE, 1F);
        expectKind(h, stack(h, "powder_lithium"), ItemHazards.Kind.HYDROACTIVE, 3F);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void rbmkFuelRodsCarryTheirOriginalHazards(GameTestHelper h) {
        for (String[] row : RBMK_RODS) {
            ItemStack stack = stack(h, row[0]);
            expect(h, row[0] + " fresh radiation", HazardRegistry.getRadiation(stack), Float.parseFloat(row[1]));
        }

        ItemStack depleted = stack(h, "rbmk_fuel_ueu");
        depleted.getOrCreateTag().putDouble("yield", 0D);
        expect(h, "depleted rbmk_fuel_ueu radiation", HazardRegistry.getRadiation(depleted), 1200F);

        ItemStack hot = stack(h, "rbmk_fuel_balefire");
        RbmkFuelRodItem.setHullHeat(hot, 500D);
        expect(h, "rbmk_fuel_balefire hot", ItemHazards.hot(hot), 40F);

        ItemStack drx = stack(h, "rbmk_fuel_drx");
        expectKind(h, drx, ItemHazards.Kind.DIGAMMA, 1F / 3F);

        List<Component> tooltip = new ArrayList<>();
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(drx, null, tooltip, TooltipFlag.Default.NORMAL));
        String digammaTag = "[" + Component.translatable("trait.digamma").getString() + "]";
        h.assertTrue(tooltip.stream().anyMatch(line -> line.getString().equals(digammaTag)),
                "the digamma rod must show its digamma warning");

        Player player = h.makeMockSurvivalPlayer();
        player.tickCount = 400;
        player.getInventory().items.set(0, drx);
        ItemHazards.applyInventory(player);
        h.assertTrue(Digamma.get(player) > 0F, "the digamma rod must dose its holder, got " + Digamma.get(player));

        expectKind(h, stack(h, "rbmk_pellet_drx"), ItemHazards.Kind.DIGAMMA, 1F / 24F);
        h.succeed();
    }
}
