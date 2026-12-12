package com.hbm.port.radiation.source;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Port of the RADIATION values in {@code com.hbm.hazard.HazardRegistry}, limited to the materials
 * that have registered blocks or items in this port.
 *
 * <p>The isotope constants are copied verbatim from the original (lines 74-110): {@code th232}
 * 0.1, {@code u} 0.35, {@code u233} 5, {@code u235} 1, {@code u238} 0.25, {@code np237} 2.5,
 * {@code pu} 7.5, {@code purg} 6.25, {@code pu238} 10, {@code pu239} 5, {@code pu240} 7.5,
 * {@code pu241} 25, {@code am241} 8.5, {@code am242} 9.5, {@code amrg} 9, {@code po210} 75,
 * {@code ra226} 7.5, {@code tc99} 2.75, {@code co60} 30, {@code sr90} 15, plus the uranium,
 * thorium, plutonium and MOX fuel constants ({@code uf} 0.5, {@code thf} 1.75, {@code puf} 4.25,
 * {@code mox} 2.5).</p>
 *
 * <p>The item shape factors are the original {@code DictFrame} multipliers: nugget 0.1, ingot 1,
 * billet 0.5, powder 3 and ore 1. Block items resolve through the block name, i.e. the material
 * constant itself. Note that 1.7.10 registered the ore dictionary key {@code block<Material>} with
 * the {@code HazardRegistry.block = 10} multiplier as well, so a literal
 * {@code HazardSystem.getHazardLevelFromStack(new ItemStack(block_uranium))} read 3.5 and
 * {@code BlockHazard} stored 0.35 per 20 ticks. This port uses the material constant for a block
 * item as specified by radiation stage 2, which makes {@code block_uranium} 0.35 and its
 * {@code BlockHazard} value 0.035. The discrepancy is documented in {@code merge/radsrc/NOTES.md};
 * no value here is invented.</p>
 *
 * <p>This class only exposes the values. Item-in-inventory radiation and the {@code BlockOutgas}
 * radon source are not part of this slice.</p>
 */
public final class HazardRegistry {
    /** {@code HazardRegistry.nugget}. */
    public static final float NUGGET = 0.1F;
    /** {@code HazardRegistry.ingot}. */
    public static final float INGOT = 1.0F;
    /** {@code HazardRegistry.billet}. */
    public static final float BILLET = 0.5F;
    /** {@code HazardRegistry.powder}. */
    public static final float POWDER = 3.0F;
    /** {@code HazardRegistry.ore}. */
    public static final float ORE = 1.0F;
    /** {@code HazardRegistry.block}; kept for reference, see the class note. */
    public static final float BLOCK = 10.0F;

    public static final float TH232 = 0.1F;
    public static final float U = 0.35F;
    public static final float U233 = 5.0F;
    public static final float U235 = 1.0F;
    public static final float U238 = 0.25F;
    public static final float UF = 0.5F;
    public static final float THF = 1.75F;
    public static final float NP237 = 2.5F;
    public static final float PU = 7.5F;
    public static final float PURG = 6.25F;
    public static final float PU238 = 10.0F;
    public static final float PU239 = 5.0F;
    public static final float PU240 = 7.5F;
    public static final float PU241 = 25.0F;
    public static final float PUF = 4.25F;
    public static final float AM241 = 8.5F;
    public static final float AM242 = 9.5F;
    public static final float AMRG = 9.0F;
    public static final float MOX = 2.5F;
    public static final float PO210 = 75.0F;
    public static final float RA226 = 7.5F;
    public static final float TC99 = 2.75F;
    public static final float CO60 = 30.0F;
    public static final float SR90 = 15.0F;

    /** Radiation hazard of the block, the value {@code BlockHazard.rad} is derived from. */
    public static float getBlockRadiation(Block block) {
        if (block == null) return 0F;
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return 0F;
        String path = key.getPath();
        if (path.startsWith("block_")) return getMaterialRadiation(path.substring(6));
        if (path.startsWith("ore_")) return getMaterialRadiation(path.substring(4)) * ORE;
        return 0F;
    }

    /** Radiation hazard of a stack: block items resolve through their block, other items by shape. */
    public static float getRadiation(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0F;
        if (stack.getItem() instanceof BlockItem blockItem) return getBlockRadiation(blockItem.getBlock());
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return 0F;
        return getItemRadiation(key.getPath());
    }

    /** Radiation hazard of a material name as used by the port's item and block ids. */
    public static float getMaterialRadiation(String material) {
        return switch (material) {
            case "th232", "thorium" -> TH232;
            case "uranium" -> U;
            case "u233" -> U233;
            case "u235" -> U235;
            case "u238" -> U238;
            case "uranium_fuel" -> UF;
            case "thorium_fuel" -> THF;
            case "neptunium" -> NP237;
            case "plutonium" -> PU;
            case "pu_mix" -> PURG;
            case "pu238" -> PU238;
            case "pu239" -> PU239;
            case "pu240" -> PU240;
            case "pu241" -> PU241;
            case "plutonium_fuel" -> PUF;
            case "am241" -> AM241;
            case "am242" -> AM242;
            case "am_mix" -> AMRG;
            case "mox_fuel" -> MOX;
            case "polonium" -> PO210;
            case "ra226" -> RA226;
            case "technetium" -> TC99;
            case "co60" -> CO60;
            case "sr90" -> SR90;
            default -> 0F;
        };
    }

    private static float getItemRadiation(String path) {
        if (path.startsWith("ingot_")) return getMaterialRadiation(path.substring(6)) * INGOT;
        if (path.startsWith("nugget_")) return getMaterialRadiation(path.substring(7)) * NUGGET;
        if (path.startsWith("billet_")) return getMaterialRadiation(path.substring(7)) * BILLET;
        if (path.startsWith("powder_")) return getMaterialRadiation(path.substring(7)) * POWDER;
        return 0F;
    }

    private HazardRegistry() { }
}
