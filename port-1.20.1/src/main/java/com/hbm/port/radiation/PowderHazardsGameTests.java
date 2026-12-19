package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Every powder keeps the hazards the 1.7.10 {@code HazardRegistry}/{@code OreDictManager} gave it:
 * RADIATION from the material, HOT/HYDROACTIVE/BLINDING/ASBESTOS/COAL from the per-entry extras,
 * each multiplied by the dust shape factor (3 for dust, 0.3 for dustSmall).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowderHazardsGameTests {
    private static final float EPS = 0.001F;

    private record Expected(String id, float rad, float hot, float hydro, float blinding, float asbestos, float coal) { }

    /** Values copied from the 1.7.10 registrations; zero means the original had no such hazard. */
    private static final Expected[] EXPECTED = {
            // OreDictManager material hazards, dust shape (x3).
            new Expected("powder_uranium", 1.05F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_thorium", 0.3F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_plutonium", 22.5F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_neptunium", 7.5F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_polonium", 225F, 9F, 0F, 0F, 0F, 0F),
            new Expected("powder_ra226", 22.5F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_actinium", 90F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_actinium_tiny", 9F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_co60", 90F, 3F, 0F, 0F, 0F, 0F),
            new Expected("powder_au198", 1500F, 15F, 0F, 0F, 0F, 0F),
            new Expected("powder_schrabidium", 45F, 0F, 0F, 150F, 0F, 0F),
            new Expected("powder_schrabidate", 4.5F, 0F, 0F, 150F, 0F, 0F),
            new Expected("powder_asbestos", 0F, 0F, 0F, 0F, 3F, 0F),
            new Expected("powder_lithium", 0F, 0F, 3F, 0F, 0F, 0F),
            new Expected("powder_lithium_tiny", 0F, 0F, 0.3F, 0F, 0F, 0F),
            new Expected("powder_sodium", 0F, 0F, 3F, 0F, 0F, 0F),
            new Expected("powder_strontium", 0F, 3F, 3F, 0F, 0F, 0F),
            new Expected("powder_sr90", 45F, 3F, 3F, 0F, 0F, 0F),
            new Expected("powder_sr90_tiny", 4.5F, 0.3F, 0.3F, 0F, 0F, 0F),
            new Expected("powder_i131", 450F, 3F, 0F, 0F, 0F, 0F),
            new Expected("powder_i131_tiny", 45F, 0.3F, 0F, 0F, 0F, 0F),
            new Expected("powder_xe135", 3750F, 30F, 0F, 0F, 0F, 0F),
            new Expected("powder_xe135_tiny", 375F, 3F, 0F, 0F, 0F, 0F),
            new Expected("powder_cs137", 60F, 9F, 9F, 0F, 0F, 0F),
            new Expected("powder_cs137_tiny", 6F, 0.9F, 0.9F, 0F, 0F, 0F),
            new Expected("powder_at209", 22500F, 60F, 0F, 0F, 0F, 0F),
            // Explicit HazardRegistry entries, not shape-scaled.
            new Expected("powder_balefire", 500F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_caesium", 0F, 3F, 1F, 0F, 0F, 0F),
            new Expected("powder_yellowcake", 1.05F, 0F, 0F, 0F, 0F, 0F),
            new Expected("powder_coltan_ore", 0F, 0F, 0F, 0F, 3F, 0F),
            // Coal dust, registered through the dustCoal/dustLignite ore dictionary entries.
            new Expected("powder_coal", 0F, 0F, 0F, 0F, 0F, 3F),
            new Expected("powder_coal_tiny", 0F, 0F, 0F, 0F, 0F, 0.3F),
            new Expected("powder_lignite", 0F, 0F, 0F, 0F, 0F, 3F),
    };

    @GameTest(template = "empty")
    public static void everyPowderKeepsItsOriginalHazards(GameTestHelper h) {
        Map<String, Expected> expected = new HashMap<>();
        for (Expected row : EXPECTED) expected.put(row.id(), row);

        for (Expected row : EXPECTED) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, row.id()));
            if (item == null) {
                h.fail("Missing powder item " + row.id());
                return;
            }
            ItemStack stack = new ItemStack(item);
            if (Math.abs(HazardRegistry.getRadiation(stack) - row.rad()) > EPS) {
                h.fail(row.id() + " radiation is " + HazardRegistry.getRadiation(stack) + ", expected " + row.rad());
                return;
            }
            if (Math.abs(ItemHazards.hot(stack) - row.hot()) > EPS) {
                h.fail(row.id() + " hot is " + ItemHazards.hot(stack) + ", expected " + row.hot());
                return;
            }
            check(h, stack, ItemHazards.Kind.HYDROACTIVE, row.hydro());
            check(h, stack, ItemHazards.Kind.BLINDING, row.blinding());
            check(h, stack, ItemHazards.Kind.ASBESTOS, row.asbestos());
            check(h, stack, ItemHazards.Kind.COAL, row.coal());
        }

        // No powder may carry a hazard that is missing from the expected table.
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace()) || !key.getPath().startsWith("powder_")) continue;
            if (expected.containsKey(key.getPath())) continue;
            ItemStack stack = new ItemStack(item);
            boolean hazardous = HazardRegistry.getRadiation(stack) > 0F || ItemHazards.hot(stack) > 0F;
            for (ItemHazards.Kind kind : ItemHazards.Kind.values()) hazardous |= ItemHazards.level(stack, kind) > 0F;
            if (hazardous) {
                h.fail(key.getPath() + " has a hazard that is not in the original table");
                return;
            }
        }
        h.succeed();
    }

    private static void check(GameTestHelper h, ItemStack stack, ItemHazards.Kind kind, float expected) {
        float actual = ItemHazards.level(stack, kind);
        if (Math.abs(actual - expected) > EPS) h.fail(stack.getDescriptionId() + " " + kind + " is " + actual + ", expected " + expected);
    }
}
